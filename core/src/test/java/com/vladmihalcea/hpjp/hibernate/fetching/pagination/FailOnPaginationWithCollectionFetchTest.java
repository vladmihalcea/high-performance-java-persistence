package com.vladmihalcea.hpjp.hibernate.fetching.pagination;

import com.vladmihalcea.hpjp.util.AbstractTest;
import com.vladmihalcea.hpjp.util.providers.Database;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.ParameterExpression;
import jakarta.persistence.criteria.Root;
import org.junit.jupiter.api.Test;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;
import java.util.stream.LongStream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * @author Vlad Mihalcea
 */
public class FailOnPaginationWithCollectionFetchTest extends AbstractTest {

    @Override
    protected Class<?>[] entities() {
        return new Class<?>[]{
            Post.class,
            PostComment.class,
        };
    }

    @Override
    protected Database database() {
        return Database.POSTGRESQL;
    }

    public static final int COMMENT_COUNT = 5;

    @Override
    protected void additionalProperties(Properties properties) {
        properties.setProperty("hibernate.query.fail_on_pagination_over_collection_fetch", "true");
    }

    @Override
    public void afterInit() {
        doInJPA(entityManager -> {
            LocalDateTime timestamp = LocalDateTime.of(
                2018, 10, 9, 12, 0, 0, 0
            );

            LongStream.rangeClosed(1, 50)
            .forEach(postId -> {
                Post post = new Post()
                .setId(postId)
                .setTitle(
                    String.format("High-Performance Java Persistence - Chapter %d",
                    postId)
                )
                .setCreatedOn(
                    Timestamp.valueOf(timestamp.plusMinutes(postId))
                );

                LongStream.rangeClosed(1, COMMENT_COUNT)
                .forEach(commentOffset -> {
                    long commentId = ((postId - 1) * COMMENT_COUNT) + commentOffset;

                    post.addComment(
                        new PostComment()
                        .setId(commentId)
                        .setReview(
                            String.format("Comment nr. %d - A must-read!", commentId)
                        )
                        .setCreatedOn(
                            Timestamp.valueOf(timestamp.plusMinutes(commentId))
                        )
                    );

                });

                entityManager.persist(post);
            });
        });
    }

    /**
     * Since Hibernate 7.4, the pagination is pushed down into a derived table
     * when the database supports OFFSET in subqueries, so no in-memory pagination
     * is needed and the fail_on_pagination_over_collection_fetch setting no longer throws.
     */
    @Test
    public void testFetchAndPaginate() {
        doInJPA(entityManager -> {
            List<Post> posts  = entityManager.createQuery("""
                select p
                from Post p
                left join fetch p.comments
                where p.title like :titlePattern
                order by p.createdOn, p.id
                """, Post.class)
            .setParameter("titlePattern", "High-Performance Java Persistence %")
            .setMaxResults(5)
            .getResultList();

            assertPostsWithComments(posts);
        });
    }

    @Test
    public void testFetchAndPaginateWithCriteriaApi() {
        doInJPA(entityManager -> {
            CriteriaBuilder builder = entityManager.getCriteriaBuilder();
            CriteriaQuery<Post> criteria = builder.createQuery(Post.class);

            Root<Post> post = criteria.from(Post.class);
            post.fetch("comments");

            ParameterExpression<String> parameterExpression = builder.parameter(String.class);

            criteria.where(
                builder.like(
                    post.get("title"),
                    parameterExpression
                )
            )
            .orderBy(
                builder.asc(
                    post.get("createdOn")
                )
            );

            List<Post> posts = entityManager
            .createQuery(criteria)
            .setParameter(parameterExpression, "High-Performance Java Persistence %")
            .setMaxResults(5)
            .getResultList();

            assertPostsWithComments(posts);
        });
    }

    private void assertPostsWithComments(List<Post> posts) {
        assertEquals(5, posts.size());
        for (int i = 0; i < posts.size(); i++) {
            Post post = posts.get(i);
            assertEquals(i + 1L, post.getId());
            assertEquals(COMMENT_COUNT, post.getComments().size());
        }
    }
}
