package com.vladmihalcea.hpjp.spring.transaction.implicit.service;

import com.vladmihalcea.hpjp.util.providers.Database;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Plays the A and C services, which read the post using the pooled connection.
 * <p>
 * Both methods run a native SQL query that returns the visible post title along
 * with the id of the database session that executed the query. A native scalar
 * query always hits the database, so the Persistence Context cannot return
 * a previously loaded value.
 *
 * @author Vlad Mihalcea
 */
@Service
public class PostReadService {

    @PersistenceContext
    private EntityManager entityManager;

    private final String titleQuery;

    public PostReadService(Database database) {
        String sessionIdFunction = switch (database) {
            case POSTGRESQL -> "pg_backend_pid()";
            case MYSQL -> "connection_id()";
            default -> throw new UnsupportedOperationException(
                String.format("The [%s] database is not supported!", database)
            );
        };
        this.titleQuery = """
            SELECT title, %s
            FROM post
            WHERE id = :id
            """.formatted(sessionIdFunction);
    }

    @Transactional(readOnly = true)
    public TitleRead findTitle(Long postId) {
        return queryTitle(postId);
    }

    /**
     * There is no Spring transaction here: the shared EntityManager creates
     * a new EntityManager for this query and closes it right after the query is
     * executed, which releases the connection to the pool.
     */
    public TitleRead findTitleWithoutTransaction(Long postId) {
        return queryTitle(postId);
    }

    private TitleRead queryTitle(Long postId) {
        Object[] result = (Object[]) entityManager
            .createNativeQuery(titleQuery)
            .setParameter("id", postId)
            .getSingleResult();

        return new TitleRead(
            (String) result[0],
            ((Number) result[1]).longValue()
        );
    }
}
