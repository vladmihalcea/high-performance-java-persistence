package com.hpjp.playground.domain.dirtychecking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.LinkedHashMap;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.Mutability;
import org.hibernate.type.SqlTypes;
import org.hibernate.type.descriptor.java.Immutability;

/**
 * Même document JSON, mais déclaré IMMUABLE avec {@code @Mutability(Immutability.class)}.
 * <p>
 * Hibernate fait alors confiance au développeur : "cette valeur ne sera jamais modifiée en place".
 * <ul>
 *   <li>pas de copie profonde : le snapshot est la MÊME référence que la valeur de l'entité ;</li>
 *   <li>au flush, equals() est appelé sur deux références identiques et répond tout de suite
 *       (AbstractMap.equals commence par {@code if (o == this) return true}).</li>
 * </ul>
 * Le revers : une modification en place modifie aussi le snapshot, Hibernate ne voit aucune
 * différence et n'écrit RIEN (perte de mise à jour silencieuse). Pour modifier la valeur,
 * il faut remplacer la référence via {@link #setAttributes(LinkedHashMap)} avec une nouvelle Map.
 */
@Entity
@Table(name = "jsonb_immutable_document")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // requis par JPA
public class ImmutableJsonbDocument {

    @Id
    private Long id;

    /*
     * Pourquoi LinkedHashMap et pas Map<String, Object> comme dans MutableJsonbDocument ?
     *
     * PIÈGE constaté avec Hibernate 7.4.15 : pour les colonnes JSON, Hibernate enregistre UN SEUL
     * descripteur (JsonJavaType) par type Java, dans un registre partagé par toute l'unité de
     * persistance. La stratégie de copie (MutabilityPlan) est fixée par le premier attribut traité.
     * Si cette entité déclarait aussi un Map<String, Object>, son @Mutability(Immutability.class)
     * pouvait être appliqué au champ de MutableJsonbDocument : ses modifications en place
     * auraient alors été perdues sans erreur (vérifié : 0 UPDATE).
     *
     * Un type Java différent donne un descripteur séparé et supprime cette contamination.
     * LinkedHashMap est aussi la Map que Jackson crée en lisant un objet JSON, donc rien d'autre
     * ne change (même contenu, même equals()).
     */
    @JdbcTypeCode(SqlTypes.JSON)
    @Mutability(Immutability.class)
    @Column(name = "attributes", nullable = false)
    @Setter // la seule façon correcte de modifier une valeur immuable : remplacer la référence
    private LinkedHashMap<String, Object> attributes;

    public ImmutableJsonbDocument(Long id, LinkedHashMap<String, Object> attributes) {
        this.id = id;
        this.attributes = attributes;
    }
}
