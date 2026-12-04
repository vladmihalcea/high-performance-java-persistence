package com.vladmihalcea.hpjp.spring.transaction.implicit.service;

import com.vladmihalcea.hpjp.util.providers.DataSourceProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.stereotype.Service;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Plays the B service, which modifies the post in a different thread.
 * <p>
 * The connection comes straight from the JDBC Driver, so B can never borrow
 * the pooled connection that A and C use. The calling thread waits until
 * the modification is committed.
 *
 * @author Vlad Mihalcea
 */
@Service
public class PostWriteService implements DisposableBean {

    private static final Logger LOGGER = LoggerFactory.getLogger(PostWriteService.class);

    private final DataSourceProvider dataSourceProvider;

    private final ExecutorService executorService = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "Writer");
        thread.setDaemon(true);
        return thread;
    });

    public PostWriteService(DataSourceProvider dataSourceProvider) {
        this.dataSourceProvider = dataSourceProvider;
    }

    public void updateTitle(Long postId, String title) {
        Future<?> update = executorService.submit(() -> {
            try (Connection connection = DriverManager.getConnection(
                    dataSourceProvider.url(),
                    dataSourceProvider.username(),
                    dataSourceProvider.password()
                );
                 PreparedStatement statement = connection.prepareStatement("""
                    UPDATE post
                    SET title = ?
                    WHERE id = ?
                    """
                 )) {
                connection.setAutoCommit(false);
                statement.setString(1, title);
                statement.setLong(2, postId);
                statement.executeUpdate();
                connection.commit();
                LOGGER.info("Committed the post title change to [{}]", title);
            }
            return null;
        });
        try {
            update.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        } catch (ExecutionException e) {
            throw new IllegalStateException(e.getCause());
        }
    }

    @Override
    public void destroy() {
        executorService.shutdownNow();
    }
}
