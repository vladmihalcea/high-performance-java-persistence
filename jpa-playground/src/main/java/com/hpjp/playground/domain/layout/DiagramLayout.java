package com.hpjp.playground.domain.layout;

/**
 * Position d'un diagramme dans la grille.
 */
public record DiagramLayout(
    String diagramId,
    int row,
    int column,
    int rowSpan,
    int columnSpan
) {
}
