package com.hpjp.playground.domain.dirtychecking;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Map;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/**
 * Document JSON avec le comportement PAR DÉFAUT d'Hibernate : la valeur est considérée mutable.
 * <p>
 * Conséquences pour le dirty checking :
 * <ul>
 *   <li>au chargement, Hibernate garde un snapshot = copie profonde de la Map, obtenue en
 *       sérialisant puis désérialisant le JSON (aller-retour Jackson) ;</li>
 *   <li>à chaque flush, il compare la Map courante au snapshot avec equals(), donc en parcourant
 *       toute la structure ;</li>
 *   <li>après chaque UPDATE, il refait une copie profonde pour le nouveau snapshot.</li>
 * </ul>
 * Une modification en place ({@code getAttributes().put(...)}) est donc bien détectée.
 * <p>
 * Attention : ce comportement suppose qu'aucun autre attribut JSON du même type Java ne soit
 * annoté {@code @Mutability(Immutability.class)} (voir le piège décrit dans {@link ImmutableJsonbDocument}).
 */
@Entity
@Table(name = "jsonb_mutable_document")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // requis par JPA
public class MutableJsonbDocument {

    // Id assigné par le code : pas de séquence, pour que la mesure ne porte que sur le JSON
    @Id
    private Long id;

    // SqlTypes.JSON -> colonne jsonb sous PostgreSQL ; (dé)sérialisation via Jackson 3
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "attributes", nullable = false)
    private Map<String, Object> attributes;

    public MutableJsonbDocument(Long id, Map<String, Object> attributes) {
        this.id = id;
        this.attributes = attributes;
    }
}
