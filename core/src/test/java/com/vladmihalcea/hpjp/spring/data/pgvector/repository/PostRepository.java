package com.vladmihalcea.hpjp.spring.data.pgvector.repository;

import com.vladmihalcea.hpjp.spring.data.pgvector.domain.Post;
import com.vladmihalcea.hpjp.spring.data.pgvector.dto.PostSearchResult;
import io.hypersistence.utils.spring.repository.BaseJpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author Vlad Mihalcea
 */
@Repository
public interface PostRepository extends BaseJpaRepository<Post, Long> {

    /**
     * Find the posts that are the closest to the provided embedding
     * using the pgvector cosine distance operator ({@code <=>}).
     */
    @Query(value = """
        SELECT
            p.id AS id,
            p.title AS title,
            p.content AS content,
            p.embedding <=> CAST(:embedding AS vector) AS distance
        FROM posts p
        ORDER BY distance
        LIMIT :limit
        """,
        nativeQuery = true
    )
    List<PostSearchResult> findMostSimilar(
        @Param("embedding") float[] embedding,
        @Param("limit") int limit
    );

    /**
     * Combine the vector similarity search with a relational filter,
     * which is something that you get for free when the embeddings
     * are stored next to your business data.
     */
    @Query(value = """
        SELECT
            p.id AS id,
            p.title AS title,
            p.content AS content,
            p.embedding <=> CAST(:embedding AS vector) AS distance
        FROM posts p
        WHERE EXISTS (
            SELECT 1
            FROM post_tags pt
            JOIN tags t ON t.id = pt.tag_id
            WHERE
                pt.post_id = p.id AND
                t.name = :tag
        )
        ORDER BY distance
        LIMIT :limit
        """,
        nativeQuery = true
    )
    List<PostSearchResult> findMostSimilarByTag(
        @Param("embedding") float[] embedding,
        @Param("tag") String tag,
        @Param("limit") int limit
    );

    /**
     * Recommend posts based on the comments a given user has upvoted.
     * <p>
     * The user interest vector is the {@code AVG} of the embeddings of all
     * the upvoted comments, and it's computed by PostgreSQL in a scalar
     * subquery, so there's no need to call the embedding model at all.
     * <p>
     * The posts that the user has already voted on are filtered out.
     */
    @Query(value = """
        SELECT
            p.id AS id,
            p.title AS title,
            p.content AS content,
            p.embedding <=> (
                SELECT AVG(pc.embedding)
                FROM user_votes uv
                JOIN post_comments pc ON pc.id = uv.comment_id
                WHERE
                    uv.user_id = :userId AND
                    uv.score > 0
            ) AS distance
        FROM posts p
        WHERE NOT EXISTS (
            SELECT 1
            FROM user_votes uv
            JOIN post_comments pc ON pc.id = uv.comment_id
            WHERE
                uv.user_id = :userId AND
                pc.post_id = p.id
        )
        ORDER BY distance
        LIMIT :limit
        """,
        nativeQuery = true
    )
    List<PostSearchResult> findRecommendedForUser(
        @Param("userId") Long userId,
        @Param("limit") int limit
    );
}
