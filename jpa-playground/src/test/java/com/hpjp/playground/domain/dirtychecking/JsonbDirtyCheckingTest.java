package com.hpjp.playground.domain.dirtychecking;

import static com.hpjp.playground.sql.SQLStatementCountValidator.assertInsertCount;
import static com.hpjp.playground.sql.SQLStatementCountValidator.assertSelectCount;
import static com.hpjp.playground.sql.SQLStatementCountValidator.assertUpdateCount;
import static org.assertj.core.api.Assertions.assertThat;

import com.hpjp.playground.TestcontainersConfiguration;
import com.hpjp.playground.sql.DataSourceProxyConfiguration;
import com.hpjp.playground.sql.SQLStatementCountValidator;
import jakarta.persistence.EntityManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.hibernate.engine.spi.SessionFactoryImplementor;
import org.hibernate.type.descriptor.java.Immutability;
import org.hibernate.type.descriptor.java.MutabilityPlan;
import org.hibernate.type.descriptor.java.spi.JsonJavaType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;

/**
 * Mesure le coût du dirty checking d'une colonne jsonb mappée sur une {@code Map<String, Object>},
 * avec et sans {@code @Mutability(Immutability.class)}.
 * <p>
 * Rappel : à chaque flush, Hibernate compare l'état courant de chaque entité gérée avec le snapshot
 * pris au chargement (le "dirty checking"). Si un attribut diffère, il génère un UPDATE.
 * <p>
 * Quatre scénarios, chacun répété {@value #ITERATIONS} fois dans le même contexte de persistance :
 * <ol>
 *   <li>mutation en place, JSON mutable (défaut)     -> 1 UPDATE par itération ;</li>
 *   <li>mutation en place, JSON immuable             -> 0 UPDATE : la modification est PERDUE ;</li>
 *   <li>flush sans modification, JSON mutable        -> 0 UPDATE, mais equals() parcourt toute la Map ;</li>
 *   <li>flush sans modification, JSON immuable       -> 0 UPDATE, comparaison quasi gratuite.</li>
 * </ol>
 * Le nombre de requêtes est vérifié avec {@link SQLStatementCountValidator}, le temps est mesuré
 * avec {@link System#nanoTime()}.
 * <p>
 * Attention : c'est une mesure indicative dans un test JUnit, pas un vrai micro-benchmark (JMH).
 * Le JIT, le GC et la latence Docker influencent les chiffres. Un tour de chauffe limite le biais
 * du JIT ; ce sont les ordres de grandeur et les écarts entre scénarios qui comptent.
 */
// showSql = false : @DataJpaTest active spring.jpa.show-sql par défaut. Écrire 10 000 requêtes sur
// la console fausserait complètement le chronométrage. Pour la même raison, on coupe les logs SQL
// et de binding activés dans application.yml.
@DataJpaTest(
    showSql = false,
    properties = {
        "logging.level.org.hibernate.SQL=off",
        "logging.level.org.hibernate.orm.jdbc.bind=off"
    }
)
// Ne pas remplacer la DataSource par une base embarquée : on veut le PostgreSQL de Testcontainers
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
// PostgreSQL 19 dans Docker + DataSource enveloppée par datasource-proxy pour compter les requêtes
@Import({TestcontainersConfiguration.class, DataSourceProxyConfiguration.class})
// Note : @DataJpaTest rend le test @Transactional. Tout s'exécute dans UNE transaction qui est
// annulée (rollback) à la fin : les UPDATE sont bien envoyés à la base à chaque flush, mais rien
// n'est conservé.
class JsonbDirtyCheckingTest {

    /** Nombre d'itérations mesurées par scénario. */
    private static final int ITERATIONS = 10_000;

    /** Itérations du tour de chauffe (résultats ignorés), pour que le JIT compile les chemins chauds. */
    private static final int WARMUP_ITERATIONS = 1_000;

    /** Nombre d'entrées dans le JSON : assez gros pour que le coût de comparaison/copie soit visible. */
    private static final int WIDGET_COUNT = 100;

    /** Les deux entités sont dans des tables différentes : elles peuvent partager le même id. */
    private static final Long DOCUMENT_ID = 1L;

    @Autowired
    private TestEntityManager testEntityManager;

    private EntityManager entityManager;

    /**
     * Valeur écrite à chaque mutation. Toujours incrémentée, pour que chaque mutation soit une vraie
     * modification par rapport au snapshot (y compris entre le tour de chauffe et la mesure).
     * Type int volontaire : Jackson relit les petits entiers JSON en Integer. Avec un long, la Map
     * contiendrait un Long et le snapshot relu un Integer : equals() renverrait false et
     * Hibernate verrait une modification qui n'existe pas.
     */
    private int revision;

    /** Résultat d'un scénario, pour le tableau final. */
    private record ScenarioResult(
        String scenario,
        boolean immutable,
        long updateCount,
        long elapsedNanos,
        int iterations
    ) {
        double totalMillis() {
            return elapsedNanos / 1_000_000.0;
        }

        double microsPerIteration() {
            return elapsedNanos / 1_000.0 / iterations;
        }
    }

    @BeforeEach
    void insertDocuments() {
        entityManager = testEntityManager.getEntityManager();

        // Le même contenu JSON dans les deux tables
        entityManager.persist(new MutableJsonbDocument(DOCUMENT_ID, buildPayload()));
        entityManager.persist(new ImmutableJsonbDocument(DOCUMENT_ID, buildPayload()));

        // flush : envoie les 2 INSERT ; clear : vide le contexte de persistance pour que chaque
        // scénario recharge son entité depuis la base (snapshot "propre", créé par Jackson)
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void measureJsonbDirtyChecking() {
        // 0. Vérifie quelle stratégie de copie (MutabilityPlan) Hibernate a retenue pour chaque champ
        assertMutabilityPlans();

        // 1. Tour de chauffe : on exécute tous les scénarios une première fois sans garder les mesures
        runAllScenarios(WARMUP_ITERATIONS);

        // 2. Mesure réelle
        List<ScenarioResult> results = runAllScenarios(ITERATIONS);

        // 3. Tableau récapitulatif
        printSummary(results);
    }

    /**
     * Lance les quatre scénarios dans l'ordre et retourne leurs résultats.
     */
    private List<ScenarioResult> runAllScenarios(int iterations) {
        List<ScenarioResult> results = new ArrayList<>();
        results.add(inPlaceMutationWithMutableJson(iterations));
        results.add(inPlaceMutationWithImmutableJson(iterations));
        results.add(flushWithoutChangeWithMutableJson(iterations));
        results.add(flushWithoutChangeWithImmutableJson(iterations));
        return results;
    }

    /**
     * Scénario 1 : mutation en place, JSON mutable (comportement par défaut).
     * <p>
     * À chaque itération :
     * <ol>
     *   <li>{@code put} modifie la Map de l'entité (le snapshot, qui est une copie, ne bouge pas) ;</li>
     *   <li>flush : equals(Map courante, snapshot) renvoie false, donc l'attribut est "dirty" ;</li>
     *   <li>Hibernate sérialise la Map en JSON et exécute l'UPDATE ;</li>
     *   <li>il refait une copie profonde (aller-retour JSON) qui devient le nouveau snapshot.</li>
     * </ol>
     */
    private ScenarioResult inPlaceMutationWithMutableJson(int iterations) {
        MutableJsonbDocument document = loadFresh(MutableJsonbDocument.class);

        // On ne compte que ce qui se passe dans la boucle (pas le SELECT du chargement)
        SQLStatementCountValidator.reset();
        long start = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            document.getAttributes().put("revision", ++revision);
            entityManager.flush();
        }

        long elapsed = System.nanoTime() - start;

        // Chaque mutation a bien produit exactement un UPDATE, et rien d'autre
        assertUpdateCount(iterations);
        assertSelectCount(0);
        assertInsertCount(0);

        // Relecture depuis la base : la dernière valeur est bien persistée
        assertThat(loadFresh(MutableJsonbDocument.class).getAttributes())
            .containsEntry("revision", revision);

        return new ScenarioResult("Mutation en place", false, iterations, elapsed, iterations);
    }

    /**
     * Scénario 2 : mutation en place, JSON immuable.
     * <p>
     * Avec Immutability, le snapshot est la MÊME instance de Map que celle de l'entité. Le
     * {@code put} modifie donc aussi le snapshot. Au flush, equals() compare l'objet avec lui-même :
     * pas de différence, donc pas d'UPDATE.
     * <p>
     * C'est la démonstration de l'"effet secondaire" : le contrat d'immuabilité a été violé et la
     * modification est perdue sans la moindre erreur. Ce scénario est rapide justement parce qu'il
     * ne fait pas le travail demandé.
     */
    private ScenarioResult inPlaceMutationWithImmutableJson(int iterations) {
        ImmutableJsonbDocument document = loadFresh(ImmutableJsonbDocument.class);

        SQLStatementCountValidator.reset();
        long start = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            document.getAttributes().put("revision", ++revision);
            entityManager.flush();
        }

        long elapsed = System.nanoTime() - start;

        // Aucun UPDATE : Hibernate n'a rien vu
        assertUpdateCount(0);
        assertSelectCount(0);
        assertInsertCount(0);

        // Preuve de la perte : en base, la clé "revision" n'a jamais été écrite.
        // (La bonne façon de faire aurait été document.setAttributes(nouvelleMap).)
        assertThat(loadFresh(ImmutableJsonbDocument.class).getAttributes())
            .doesNotContainKey("revision");

        return new ScenarioResult("Mutation en place", true, 0, elapsed, iterations);
    }

    /**
     * Scénario 3 : flush sans modification, JSON mutable.
     * <p>
     * Rien ne change, donc aucun UPDATE. Mais à chaque flush, Hibernate appelle quand même
     * equals(Map courante, snapshot) sur deux instances DIFFÉRENTES : la comparaison parcourt
     * toutes les entrées, y compris les Maps et listes imbriquées. C'est le coût "caché" du
     * dirty checking d'un JSON mutable, payé à chaque flush tant que l'entité est gérée.
     */
    private ScenarioResult flushWithoutChangeWithMutableJson(int iterations) {
        MutableJsonbDocument document = loadFresh(MutableJsonbDocument.class);

        SQLStatementCountValidator.reset();
        long start = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            entityManager.flush();
        }

        long elapsed = System.nanoTime() - start;

        assertUpdateCount(0);
        assertSelectCount(0);
        assertInsertCount(0);
        // L'entité est toujours gérée : le flush a bien eu quelque chose à vérifier
        assertThat(entityManager.contains(document)).isTrue();

        return new ScenarioResult("Flush sans modification", false, 0, elapsed, iterations);
    }

    /**
     * Scénario 4 : flush sans modification, JSON immuable.
     * <p>
     * Le snapshot et la valeur courante sont la même référence : equals() répond true dès son
     * premier test ({@code o == this}) sans parcourir la Map. Le dirty checking de cet attribut ne
     * coûte presque rien, quelle que soit la taille du JSON.
     */
    private ScenarioResult flushWithoutChangeWithImmutableJson(int iterations) {
        ImmutableJsonbDocument document = loadFresh(ImmutableJsonbDocument.class);

        SQLStatementCountValidator.reset();
        long start = System.nanoTime();

        for (int i = 0; i < iterations; i++) {
            entityManager.flush();
        }

        long elapsed = System.nanoTime() - start;

        assertUpdateCount(0);
        assertSelectCount(0);
        assertInsertCount(0);
        assertThat(entityManager.contains(document)).isTrue();

        return new ScenarioResult("Flush sans modification", true, 0, elapsed, iterations);
    }

    /**
     * Vide le contexte de persistance puis recharge l'entité depuis la base.
     * Chaque scénario part ainsi d'un contexte qui ne contient que son entité, avec un snapshot
     * fraîchement créé à partir du JSON lu en base.
     */
    private <T> T loadFresh(Class<T> entityClass) {
        entityManager.clear();
        return entityManager.find(entityClass, DOCUMENT_ID);
    }

    /**
     * Vérifie, via le métamodèle Hibernate, la stratégie de copie (MutabilityPlan) de l'attribut
     * "attributes" de chaque entité :
     * <ul>
     *   <li>sans annotation : le plan est le {@link JsonJavaType} lui-même. Sa copie profonde
     *       sérialise la Map en JSON puis la relit (toString + fromString via Jackson) ;</li>
     *   <li>avec {@code @Mutability(Immutability.class)} : le plan Immutability (pas de copie).</li>
     * </ul>
     * Cette vérification sert aussi de garde-fou contre le piège décrit dans
     * {@link ImmutableJsonbDocument} : si l'Immutability "contaminait" l'entité mutable, le test
     * échouerait ici, avant de produire des chiffres faux.
     */
    private void assertMutabilityPlans() {
        MutabilityPlan<?> mutablePlan = mutabilityPlanOf(MutableJsonbDocument.class);
        MutabilityPlan<?> immutablePlan = mutabilityPlanOf(ImmutableJsonbDocument.class);

        System.out.printf("%nMutabilityPlan sans annotation : %s (mutable = %s)%n",
            mutablePlan.getClass().getName(), mutablePlan.isMutable());
        System.out.printf("MutabilityPlan avec Immutability : %s (mutable = %s)%n",
            immutablePlan.getClass().getName(), immutablePlan.isMutable());

        assertThat(mutablePlan).isInstanceOf(JsonJavaType.class);
        assertThat(mutablePlan.isMutable()).isTrue();
        assertThat(immutablePlan).isInstanceOf(Immutability.class);
        assertThat(immutablePlan.isMutable()).isFalse();
    }

    private MutabilityPlan<?> mutabilityPlanOf(Class<?> entityClass) {
        return entityManager.getEntityManagerFactory()
            .unwrap(SessionFactoryImplementor.class)
            .getMappingMetamodel()
            .getEntityDescriptor(entityClass)
            .findAttributeMapping("attributes")
            .getAttributeMetadata()
            .getMutabilityPlan();
    }

    /**
     * Construit un JSON de {@value #WIDGET_COUNT} widgets, chacun étant une Map imbriquée
     * contenant une liste. Seuls des int, String et boolean : des types que Jackson relit à l'identique.
     * Type de retour LinkedHashMap : utilisable par les deux entités (voir ImmutableJsonbDocument).
     */
    private static LinkedHashMap<String, Object> buildPayload() {
        LinkedHashMap<String, Object> payload = new LinkedHashMap<>();
        for (int i = 0; i < WIDGET_COUNT; i++) {
            Map<String, Object> widget = new LinkedHashMap<>();
            widget.put("type", i % 2 == 0 ? "chart" : "table");
            widget.put("x", i % 12);
            widget.put("y", i / 12);
            widget.put("visible", true);
            widget.put("tags", List.of("sales", "region-" + (i % 5), "q" + (i % 4 + 1)));
            payload.put("widget-" + i, widget);
        }
        return payload;
    }

    /**
     * Affiche le tableau récapitulatif des quatre scénarios mesurés.
     */
    private static void printSummary(List<ScenarioResult> results) {
        String line = "+---+--------------------------+--------------+--------+-------------+-----------------+";
        StringBuilder table = new StringBuilder()
            .append(System.lineSeparator())
            .append("Dirty checking jsonb : ").append(ITERATIONS).append(" itérations par scénario, ")
            .append(WIDGET_COUNT).append(" widgets dans le JSON").append(System.lineSeparator())
            .append(line).append(System.lineSeparator())
            .append(String.format("| # | %-24s | %-12s | %6s | %11s | %15s |%n",
                "Scénario", "Immutability", "UPDATE", "Total (ms)", "µs / itération"))
            .append(line).append(System.lineSeparator());

        for (int i = 0; i < results.size(); i++) {
            ScenarioResult result = results.get(i);
            table.append(String.format("| %d | %-24s | %-12s | %6d | %11.1f | %15.2f |%n",
                i + 1,
                result.scenario(),
                result.immutable() ? "oui" : "non",
                result.updateCount(),
                result.totalMillis(),
                result.microsPerIteration()));
        }

        table.append(line).append(System.lineSeparator())
            .append("Scénario 2 : 0 UPDATE = modification PERDUE (contrat d'immuabilité violé).")
            .append(System.lineSeparator())
            .append(String.format("Flush sans modification : le JSON immuable est %.1fx plus rapide que le mutable.%n",
                results.get(2).elapsedNanos() / (double) results.get(3).elapsedNanos()));

        System.out.println(table);
    }
}
