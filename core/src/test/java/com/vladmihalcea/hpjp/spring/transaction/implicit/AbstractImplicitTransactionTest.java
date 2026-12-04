package com.vladmihalcea.hpjp.spring.transaction.implicit;

import com.vladmihalcea.hpjp.spring.common.AbstractSpringTest;
import com.vladmihalcea.hpjp.spring.common.domain.Post;
import com.vladmihalcea.hpjp.spring.common.domain.PostComment;
import com.vladmihalcea.hpjp.spring.transaction.implicit.service.ForumFacade;
import com.vladmihalcea.hpjp.spring.transaction.implicit.service.ForumFacade.TitleReads;
import com.vladmihalcea.hpjp.spring.transaction.implicit.service.PostReadService;
import com.vladmihalcea.hpjp.spring.transaction.implicit.service.PostWriteService;
import com.vladmihalcea.hpjp.spring.transaction.implicit.service.TitleRead;
import com.vladmihalcea.hpjp.util.providers.DataSourceProvider;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.transaction.annotation.Isolation;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The connection pool disables auto-commit, and the test calls a service that is
 * not {@code @Transactional}, which in turn calls:
 * <ol>
 * <li>A, which reads the post using the single pooled connection,</li>
 * <li>B, which modifies the post in a different thread, using a different physical
 * connection, and commits,</li>
 * <li>C, which reads the post using the same pooled connection as A.</li>
 * </ol>
 * Does C see the change committed by B, or the snapshot taken by A?
 * <p>
 * Each subclass runs these tests on a given database and isolation level.
 *
 * @author Vlad Mihalcea
 */
public abstract class AbstractImplicitTransactionTest extends AbstractSpringTest {

    public static final String ORIGINAL_TITLE = "High-Performance Java Persistence, 1st edition";
    public static final String FIRST_UPDATE_TITLE = "High-Performance Java Persistence, 2nd edition";
    public static final String SECOND_UPDATE_TITLE = "High-Performance Java Persistence, 3rd edition";

    @Autowired
    private ForumFacade forumFacade;

    @Autowired
    private PostReadService postReadService;

    @Autowired
    private PostWriteService postWriteService;

    @Autowired
    private DataSourceProvider dataSourceProvider;

    @Autowired
    private Isolation isolation;

    private Long postId;

    @Override
    protected Class<?>[] entities() {
        return new Class[]{
            PostComment.class,
            Post.class,
        };
    }

    @Override
    protected void afterInit() {
        postId = transactionTemplate.execute(transactionStatus -> {
            Post post = new Post()
                .setTitle(ORIGINAL_TITLE)
                .setSlug("high-performance-java-persistence");
            entityManager.persist(post);
            return post.getId();
        });
    }

    /**
     * A and C are {@code @Transactional}, so Spring commits A's transaction when A returns.
     * C runs in a new database transaction, so it sees B's change, even on Repeatable Read.
     */
    @Test
    public void testTransactionalReadsCalledByNonTransactionalService() {
        TitleReads reads = forumFacade.readUpdateReadUsingTransactionalReads(postId, FIRST_UPDATE_TITLE);

        assertEquals(reads.before().sessionId(), reads.after().sessionId());
        assertEquals(ORIGINAL_TITLE, reads.before().title());
        assertEquals(FIRST_UPDATE_TITLE, reads.after().title());
    }

    /**
     * A and C run without a Spring transaction, yet each SELECT runs in an implicit database
     * transaction since auto-commit is disabled. Nobody commits it, but HikariCP rolls it back
     * when Hibernate closes the connection after A's query. C runs in a new database transaction,
     * so it sees B's change, even on Repeatable Read.
     */
    @Test
    public void testNonTransactionalReadsCalledByNonTransactionalService() {
        TitleReads reads = forumFacade.readUpdateReadUsingNonTransactionalReads(postId, FIRST_UPDATE_TITLE);

        assertEquals(reads.before().sessionId(), reads.after().sessionId());
        assertEquals(ORIGINAL_TITLE, reads.before().title());
        assertEquals(FIRST_UPDATE_TITLE, reads.after().title());
    }

    /**
     * A's snapshot is not taken when the Spring transaction starts, since starting the transaction
     * does not execute any statement. It is taken by A's first query. On Repeatable Read,
     * the following queries in the same transaction reuse that snapshot.
     */
    @Test
    public void testReadsWithinTheSameTransaction() {
        List<TitleRead> reads = transactionTemplate.execute(transactionStatus -> {
            postWriteService.updateTitle(postId, FIRST_UPDATE_TITLE);
            TitleRead firstRead = postReadService.findTitle(postId);

            postWriteService.updateTitle(postId, SECOND_UPDATE_TITLE);
            TitleRead secondRead = postReadService.findTitle(postId);

            return List.of(firstRead, secondRead);
        });

        assertEquals(reads.get(0).sessionId(), reads.get(1).sessionId());
        assertEquals(FIRST_UPDATE_TITLE, reads.get(0).title());
        assertEquals(
            isRepeatableRead() ? FIRST_UPDATE_TITLE : SECOND_UPDATE_TITLE,
            reads.get(1).title()
        );
    }

    /**
     * What C would see if nobody ended the implicit transaction started by A,
     * for example, if the pool did not roll back the connection when A returned it.
     */
    @Test
    public void testImplicitTransactionThatNobodyEnds() throws SQLException {
        try (Connection connection = DriverManager.getConnection(
            dataSourceProvider.url(),
            dataSourceProvider.username(),
            dataSourceProvider.password()
        )) {
            connection.setTransactionIsolation(isolation.value());
            connection.setAutoCommit(false);

            //Disabling auto-commit does not take a snapshot, the first query does
            postWriteService.updateTitle(postId, FIRST_UPDATE_TITLE);
            assertEquals(FIRST_UPDATE_TITLE, selectTitle(connection));

            //Without commit or rollback, the second query runs in the same transaction
            postWriteService.updateTitle(postId, SECOND_UPDATE_TITLE);
            assertEquals(
                isRepeatableRead() ? FIRST_UPDATE_TITLE : SECOND_UPDATE_TITLE,
                selectTitle(connection)
            );

            //That's what HikariCP does when closing a connection with uncommitted statements
            connection.rollback();
            assertEquals(SECOND_UPDATE_TITLE, selectTitle(connection));
            connection.rollback();
        }
    }

    private boolean isRepeatableRead() {
        assertTrue(
            isolation == Isolation.READ_COMMITTED || isolation == Isolation.REPEATABLE_READ,
            String.format("The [%s] isolation level is not supported by this test!", isolation)
        );
        return isolation == Isolation.REPEATABLE_READ;
    }

    private String selectTitle(Connection connection) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement("""
                SELECT title
                FROM post
                WHERE id = ?
                """
        )) {
            statement.setLong(1, postId);
            try (ResultSet resultSet = statement.executeQuery()) {
                assertTrue(resultSet.next());
                return resultSet.getString(1);
            }
        }
    }
}
