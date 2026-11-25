package com.vladmihalcea.hpjp.spring.data.pgvector.dto;

/**
 * Projection returned by the vector similarity queries.
 * <p>
 * It doesn't contain the 1024-dimension embedding, as there's
 * no reason to fetch it when displaying the search results.
 *
 * @author Vlad Mihalcea
 */
public record PostSearchResult(
    Long id,
    String title,
    String content,
    Double distance
) {
}
