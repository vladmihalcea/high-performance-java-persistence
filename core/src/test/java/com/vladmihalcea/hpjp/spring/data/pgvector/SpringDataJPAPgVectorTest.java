package com.vladmihalcea.hpjp.spring.data.pgvector;

import com.vladmihalcea.hpjp.spring.common.AbstractSpringTest;
import com.vladmihalcea.hpjp.spring.data.pgvector.config.SpringDataJPAPgVectorConfiguration;
import com.vladmihalcea.hpjp.spring.data.pgvector.domain.*;
import com.vladmihalcea.hpjp.spring.data.pgvector.dto.PostSearchResult;
import com.vladmihalcea.hpjp.spring.data.pgvector.repository.PostRepository;
import com.vladmihalcea.hpjp.spring.data.pgvector.repository.TagRepository;
import com.vladmihalcea.hpjp.spring.data.pgvector.repository.UserRepository;
import com.vladmihalcea.hpjp.spring.data.pgvector.repository.UserVoteRepository;
import com.vladmihalcea.hpjp.spring.data.pgvector.service.ForumService;
import jakarta.persistence.Tuple;
import org.junit.jupiter.api.Test;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.test.context.TestPropertySource;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

/**
 * @author Vlad Mihalcea
 */
@ContextConfiguration(classes = SpringDataJPAPgVectorConfiguration.class)
@TestPropertySource(properties = {
    "ollama.base-url=http://localhost:11434",
    //bge-m3 generates 1024-dimension embeddings, hence the vector(1024) column type
    "ollama.embedding-model=bge-m3",
    "ollama.chat-model=qwen3:8b"
})
public class SpringDataJPAPgVectorTest extends AbstractSpringTest {

    @Autowired
    private PostRepository postRepository;

    @Autowired
    private TagRepository tagRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserVoteRepository userVoteRepository;

    @Autowired
    private ForumService forumService;

    @Autowired
    private EmbeddingModel embeddingModel;

    @Override
    protected Class<?>[] entities() {
        return new Class[]{
            UserVote.class,
            PostComment.class,
            Post.class,
            Tag.class,
            User.class
        };
    }

    @Override
    public void afterInit() {
        Map<String, Tag> tags = tagRepository.persistAll(
            Stream.of(
                "Hibernate", "JPA", "JDBC", "SQL", "PostgreSQL",
                "Spring", "Performance", "Concurrency", "Caching", "Transactions"
            )
            .map(name -> new Tag().setName(name))
            .toList()
        )
        .stream()
        .collect(Collectors.toMap(Tag::getName, Function.identity()));

        User alice = new User()
            .setId(1L)
            .setFirstName("Alice")
            .setLastName("Smith");

        User bob = new User()
            .setId(2L)
            .setFirstName("Bob")
            .setLastName("Johnson");

        userRepository.persistAll(List.of(alice, bob));

        List<Post> posts = forumService.createPosts(
            List.of(
                new Post()
                    .setId(1L)
                    .setTitle("How to batch INSERT and UPDATE statements with Hibernate")
                    .setContent("""
                        Sending one statement per entity requires a database roundtrip for every row.
                        By setting the hibernate.jdbc.batch_size configuration property, Hibernate groups
                        multiple INSERT and UPDATE statements into a single JDBC batch, and the
                        order_inserts and order_updates properties make sure that the statements
                        targeting the same table can be batched together.
                        """)
                    .addTag(tags.get("Hibernate"))
                    .addTag(tags.get("JDBC"))
                    .addTag(tags.get("Performance")),
                new Post()
                    .setId(2L)
                    .setTitle("Why you should use a database connection pool")
                    .setContent("""
                        Acquiring a physical database connection requires a TCP handshake, authentication,
                        and session setup, which is very expensive. A connection pool like HikariCP reuses
                        physical connections, and FlexyPool can help you monitor and size the pool
                        according to your actual workload.
                        """)
                    .addTag(tags.get("JDBC"))
                    .addTag(tags.get("Performance")),
                new Post()
                    .setId(3L)
                    .setTitle("The best way to fix the N+1 query problem")
                    .setContent("""
                        The N+1 query issue occurs when a lazy association is initialized in a loop,
                        executing one additional SELECT for every parent record. Use JOIN FETCH,
                        entity graphs, or DTO projections to fetch all the data you need in a single query,
                        and assert the number of executed statements in your integration tests.
                        """)
                    .addTag(tags.get("Hibernate"))
                    .addTag(tags.get("JPA"))
                    .addTag(tags.get("Performance")),
                new Post()
                    .setId(4L)
                    .setTitle("Optimistic vs. pessimistic locking")
                    .setContent("""
                        Optimistic locking uses a @Version attribute to detect conflicting updates
                        and prevent lost updates without holding any database lock. Pessimistic locking
                        acquires row-level locks with SELECT ... FOR UPDATE, blocking concurrent writers
                        until the current transaction ends.
                        """)
                    .addTag(tags.get("JPA"))
                    .addTag(tags.get("Concurrency")),
                new Post()
                    .setId(5L)
                    .setTitle("How does MVCC work in PostgreSQL")
                    .setContent("""
                        PostgreSQL implements Multi-Version Concurrency Control by storing multiple versions
                        of every table row and using the xmin and xmax system columns to decide which tuple
                        version is visible to a given transaction snapshot. Readers don't block writers,
                        and writers don't block readers, while VACUUM reclaims the space taken by dead tuples.
                        """)
                    .addTag(tags.get("PostgreSQL"))
                    .addTag(tags.get("Concurrency")),
                new Post()
                    .setId(6L)
                    .setTitle("A beginner's guide to database deadlocks")
                    .setContent("""
                        A deadlock happens when two transactions hold a lock that the other one needs,
                        so neither of them can make progress. The database detects the cycle and aborts
                        one of the transactions, so you should acquire locks in a consistent order
                        and retry the transaction that was rolled back.
                        """)
                    .addTag(tags.get("SQL"))
                    .addTag(tags.get("Concurrency"))
                    .addTag(tags.get("Transactions")),
                new Post()
                    .setId(7L)
                    .setTitle("How to choose the right PostgreSQL index")
                    .setContent("""
                        A B-Tree index can speed up equality and range predicates, as well as ORDER BY clauses,
                        while GIN indexes are better suited for JSONB, arrays, and full-text search.
                        Use EXPLAIN ANALYZE to validate that the execution plan uses the index you created.
                        """)
                    .addTag(tags.get("PostgreSQL"))
                    .addTag(tags.get("SQL"))
                    .addTag(tags.get("Performance")),
                new Post()
                    .setId(8L)
                    .setTitle("How to use the Hibernate second-level cache")
                    .setContent("""
                        The second-level cache stores entities, collections, and query results across
                        multiple Persistence Contexts, so frequently read data can be loaded without
                        hitting the database. Choose the right cache concurrency strategy, like READ_WRITE
                        or NONSTRICT_READ_WRITE, to balance consistency and performance.
                        """)
                    .addTag(tags.get("Hibernate"))
                    .addTag(tags.get("Caching"))
                    .addTag(tags.get("Performance")),
                new Post()
                    .setId(9L)
                    .setTitle("Spring read-only transactions")
                    .setContent("""
                        Marking a service method with @Transactional(readOnly = true) allows Hibernate
                        to skip the dirty checking mechanism, and you can use it to route the read-only
                        transactions to a database replica. The Spring transaction propagation rules decide
                        whether a method joins the current transaction or starts a new one.
                        """)
                    .addTag(tags.get("Spring"))
                    .addTag(tags.get("Transactions")),
                new Post()
                    .setId(10L)
                    .setTitle("Keyset pagination with SQL")
                    .setContent("""
                        OFFSET pagination gets slower as the page number grows because the database
                        still has to scan and discard all the skipped rows. Keyset pagination uses the
                        last seen key in the WHERE clause, so every page can be fetched efficiently
                        using an index.
                        """)
                    .addTag(tags.get("SQL"))
                    .addTag(tags.get("Performance"))
            )
        );

        Post batching = posts.get(0);
        Post connectionPool = posts.get(1);
        Post locking = posts.get(3);
        Post mvcc = posts.get(4);

        List<PostComment> comments = forumService.createComments(
            List.of(
                new PostComment()
                    .setPost(batching)
                    .setReview("Setting reWriteBatchedInserts in the PostgreSQL JDBC Driver made our bulk imports five times faster."),
                new PostComment()
                    .setPost(batching)
                    .setReview("Don't forget that the IDENTITY generator disables JDBC batch inserts, so use SEQUENCE instead."),
                new PostComment()
                    .setPost(connectionPool)
                    .setReview("Our response time dropped significantly after we reduced the HikariCP maximum pool size."),
                new PostComment()
                    .setPost(connectionPool)
                    .setReview("Opening a new database connection for every HTTP request was killing our throughput."),
                new PostComment()
                    .setPost(locking)
                    .setReview("The @Version attribute saved us from lost updates when two admins edited the same order."),
                new PostComment()
                    .setPost(locking)
                    .setReview("SELECT FOR UPDATE caused lock contention under heavy load, so we switched to optimistic locking."),
                new PostComment()
                    .setPost(mvcc)
                    .setReview("Long-running transactions prevent VACUUM from removing dead tuples, so keep them short."),
                new PostComment()
                    .setPost(mvcc)
                    .setReview("Finally, I understand why readers don't block writers in PostgreSQL!")
            )
        );

        userVoteRepository.persistAll(
            List.of(
                //Alice is interested in performance tuning
                new UserVote().setUser(alice).setComment(comments.get(0)).setScore(1),
                new UserVote().setUser(alice).setComment(comments.get(2)).setScore(1),
                //Bob is interested in concurrency control
                new UserVote().setUser(bob).setComment(comments.get(4)).setScore(1),
                new UserVote().setUser(bob).setComment(comments.get(6)).setScore(1),
                new UserVote().setUser(bob).setComment(comments.get(1)).setScore(-1)
            )
        );
    }

    @Test
    public void testVectorMapping() {
        Post post = postRepository.findById(1L).orElseThrow();

        float[] embedding = post.getEmbedding();
        assertEquals(1024, embedding.length);

        Tuple vectorInfo = (Tuple) entityManager.createNativeQuery("""
            SELECT
                vector_dims(embedding) AS dimensions,
                vector_norm(embedding) AS norm
            FROM posts
            WHERE id = :id
            """, Tuple.class)
        .setParameter("id", post.getId())
        .getSingleResult();

        int dimensions = ((Number) vectorInfo.get("dimensions")).intValue();
        double norm = ((Number) vectorInfo.get("norm")).doubleValue();

        LOGGER.info(
            "The [{}] post embedding has {} dimensions and its norm is {}",
            post.getTitle(),
            dimensions,
            norm
        );

        assertEquals(1024, dimensions);
        //The bge-m3 embeddings are normalized
        assertEquals(1.0, norm, 0.001);
    }

    @Test
    public void testSemanticSearch() {
        List<PostSearchResult> results = forumService.findSimilarPosts(
            "How can I group many writes so they are sent to the database in a single roundtrip?",
            3
        );

        logResults(results);
        assertEquals(1L, results.get(0).id());

        results = forumService.findSimilarPosts(
            "Two transactions are waiting for each other, and one of them gets aborted.",
            3
        );

        logResults(results);
        assertEquals(6L, results.get(0).id());
    }

    @Test
    public void testSemanticSearchByTag() {
        String query = "How can I make my SQL queries run faster?";

        List<PostSearchResult> results = forumService.findSimilarPosts(query, 3);
        logResults(results);

        List<PostSearchResult> postgreSQLResults = forumService.findSimilarPosts(query, "PostgreSQL", 3);
        logResults(postgreSQLResults);

        assertEquals(2, postgreSQLResults.size());
        assertEquals(7L, postgreSQLResults.get(0).id());
    }

    @Test
    public void testDistanceOperators() {
        float[] queryEmbedding = embeddingModel.embed("How can I prevent lost updates?");

        List<Tuple> tuples = entityManager.createNativeQuery("""
            SELECT
                p.title AS title,
                p.embedding <=> CAST(:embedding AS vector) AS cosine_distance,
                p.embedding <-> CAST(:embedding AS vector) AS euclidean_distance,
                p.embedding <#> CAST(:embedding AS vector) AS negative_inner_product,
                p.embedding <+> CAST(:embedding AS vector) AS taxicab_distance
            FROM posts p
            ORDER BY cosine_distance
            LIMIT 3
            """, Tuple.class)
        .setParameter("embedding", queryEmbedding)
        .getResultList();

        for (Tuple tuple : tuples) {
            double cosineDistance = ((Number) tuple.get("cosine_distance")).doubleValue();
            double euclideanDistance = ((Number) tuple.get("euclidean_distance")).doubleValue();
            double negativeInnerProduct = ((Number) tuple.get("negative_inner_product")).doubleValue();
            double taxicabDistance = ((Number) tuple.get("taxicab_distance")).doubleValue();

            LOGGER.info(
                "Post: [{}], cosine distance: {}, Euclidean distance: {}, negative inner product: {}, taxicab distance: {}",
                tuple.get("title"),
                cosineDistance,
                euclideanDistance,
                negativeInnerProduct,
                taxicabDistance
            );

            //For normalized vectors, the cosine distance is 1 - inner product
            assertEquals(cosineDistance, 1 + negativeInnerProduct, 0.001);
            //and the squared Euclidean distance is 2 * cosine distance
            assertEquals(euclideanDistance * euclideanDistance, 2 * cosineDistance, 0.001);
        }

        assertEquals("Optimistic vs. pessimistic locking", tuples.get(0).get("title"));
    }

    @Test
    public void testHNSWIndex() {
        float[] queryEmbedding = embeddingModel.embed("How can I prevent lost updates?");

        List<String> executionPlan = transactionTemplate.execute(transactionStatus -> {
            //With only 10 rows, PostgreSQL would choose a Seq Scan
            entityManager.createNativeQuery("SET LOCAL enable_seqscan = off").executeUpdate();
            entityManager.createNativeQuery("SET LOCAL hnsw.ef_search = 100").executeUpdate();

            return entityManager.createNativeQuery("""
                EXPLAIN
                SELECT p.id
                FROM posts p
                ORDER BY p.embedding <=> CAST(:embedding AS vector)
                LIMIT 3
                """, String.class)
            .setParameter("embedding", queryEmbedding)
            .getResultList();
        });

        LOGGER.info("Execution plan:\n{}", String.join("\n", executionPlan));

        assertTrue(
            executionPlan
                .stream()
                .anyMatch(line -> line.contains("Index Scan using idx_posts_embedding"))
        );
    }

    @Test
    public void testRecommendations() {
        List<PostSearchResult> aliceRecommendations = forumService.findRecommendedPosts(1L, 3);
        LOGGER.info("Alice's recommendations");
        logResults(aliceRecommendations);

        List<PostSearchResult> bobRecommendations = forumService.findRecommendedPosts(2L, 3);
        LOGGER.info("Bob's recommendations");
        logResults(bobRecommendations);

        //Alice has voted on the batching and connection pool posts
        assertTrue(aliceRecommendations.stream().noneMatch(post -> post.id() <= 2L));
        //Bob has voted on the batching, locking, and MVCC posts
        assertTrue(bobRecommendations.stream().noneMatch(post -> Arrays.asList(1L, 4L, 5L).contains(post.id())));

        assertEquals(6L, bobRecommendations.get(0).id());
    }

    @Test
    public void testUpdatePost() {
        String query = "Which index should I use for a huge append-only time-series table?";

        float[] oldEmbedding = postRepository.findById(7L).orElseThrow().getEmbedding();
        double oldDistance = distanceFromPost(query, 7L);

        forumService.updatePost(7L, "How to choose the right PostgreSQL index", """
            A B-Tree index can speed up equality and range predicates, as well as ORDER BY clauses,
            while GIN indexes are better suited for JSONB, arrays, and full-text search.
            For very large append-only tables, like time-series data, a BRIN index is much smaller
            than a B-Tree index since it only stores the min and max values of each block range.
            Use EXPLAIN ANALYZE to validate that the execution plan uses the index you created.
            """
        );

        float[] newEmbedding = postRepository.findById(7L).orElseThrow().getEmbedding();
        double newDistance = distanceFromPost(query, 7L);

        LOGGER.info("The distance went from {} to {}", oldDistance, newDistance);

        assertFalse(Arrays.equals(oldEmbedding, newEmbedding));
        assertTrue(newDistance < oldDistance);
    }

    @Test
    public void testRetrievalAugmentedGeneration() {
        String question = "How can I speed up saving thousands of entities with Hibernate?";

        String answer = forumService.answer(question);

        LOGGER.info("Question: {}\nAnswer: {}", question, answer);

        assertTrue(answer.toLowerCase().contains("batch"));
    }

    private double distanceFromPost(String query, Long postId) {
        return forumService.findSimilarPosts(query, 10)
            .stream()
            .filter(post -> post.id().equals(postId))
            .findFirst()
            .orElseThrow()
            .distance();
    }

    private void logResults(List<PostSearchResult> results) {
        for (PostSearchResult result : results) {
            LOGGER.info("Post: [{}], distance: {}", result.title(), result.distance());
        }
    }
}
