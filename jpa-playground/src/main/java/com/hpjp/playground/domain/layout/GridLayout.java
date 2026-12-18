package com.hpjp.playground.domain.layout;

import java.util.List;

/**
 * Valeur stockée telle quelle dans la colonne jsonb.
 */
public record GridLayout(
    int schemaVersion,
    List<DiagramLayout> diagrams
) {
}
