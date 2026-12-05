package com.hpjp.playground.domain.layout;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.UuidGenerator;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "diagram_grid_layout_json")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED) // requis par JPA, pas destiné au code métier
public class DiagramGridLayoutJson {

    // UUID v7 : ordonné dans le temps, donc des insertions en fin d'index B-tree
    // (contrairement au UUID v4 aléatoire qui fragmente l'index)
    @Id
    @GeneratedValue
    @UuidGenerator(style = UuidGenerator.Style.VERSION_7)
    private UUID id;

    // SqlTypes.JSON est mappé sur jsonb par le dialecte PostgreSQL
    @Setter
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "layout", nullable = false)
    private GridLayout layout;

    public DiagramGridLayoutJson(GridLayout layout) {
        this.layout = layout;
    }
}
