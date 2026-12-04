package com.vladmihalcea.hpjp.spring.transaction.implicit.config;

import com.vladmihalcea.hpjp.spring.common.config.CommonSpringConfiguration;
import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import net.ttddyy.dsproxy.support.ProxyDataSourceBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.transaction.annotation.Isolation;

import javax.sql.DataSource;
import java.sql.Connection;

/**
 * The connection pool has a single connection, so every service call that borrows
 * a connection from the pool gets the very same physical connection.
 * <p>
 * Auto-commit is disabled at the pool level, and the isolation level is set at the
 * pool level too, so it applies to reads that run without a Spring transaction.
 * <p>
 * The physical {@link DataSource} is proxied underneath HikariCP, so the test log
 * shows every commit and rollback that reaches the database connection, no matter
 * whether Spring or HikariCP issued it.
 *
 * @author Vlad Mihalcea
 */
@ComponentScan("com.vladmihalcea.hpjp.spring.transaction.implicit.service")
public abstract class ImplicitTransactionConfiguration extends CommonSpringConfiguration {

    private static final Logger LOGGER = LoggerFactory.getLogger(ImplicitTransactionConfiguration.class);

    public abstract Isolation isolation();

    @Override
    public DataSource poolingDataSource() {
        HikariConfig hikariConfig = new HikariConfig();
        hikariConfig.setMaximumPoolSize(1);
        hikariConfig.setAutoCommit(false);
        hikariConfig.setTransactionIsolation("TRANSACTION_" + isolation().name());
        hikariConfig.setDataSource(physicalDataSource());
        return new HikariDataSource(hikariConfig);
    }

    private DataSource physicalDataSource() {
        return ProxyDataSourceBuilder
            .create(dataSourceProvider().dataSource())
            .name("PHYSICAL_DATA_SOURCE")
            .afterMethod(context -> {
                String methodName = context.getMethod().getName();
                if (context.getTarget() instanceof Connection connection &&
                    (methodName.equals("commit") || methodName.equals("rollback"))) {
                    LOGGER.info("Physical connection [{}] executed {}", connection, methodName);
                }
            })
            .build();
    }
}
