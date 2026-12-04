package com.vladmihalcea.hpjp.spring.transaction.implicit;

import com.vladmihalcea.hpjp.spring.transaction.implicit.config.ImplicitTransactionConfiguration;
import com.vladmihalcea.hpjp.util.providers.Database;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.test.context.ContextConfiguration;
import org.springframework.transaction.annotation.Isolation;

/**
 * @author Vlad Mihalcea
 */
@ContextConfiguration(classes = MySQLReadCommittedImplicitTransactionTest.MySQLReadCommittedConfiguration.class)
public class MySQLReadCommittedImplicitTransactionTest extends AbstractImplicitTransactionTest {

    @Configuration
    public static class MySQLReadCommittedConfiguration extends ImplicitTransactionConfiguration {

        @Override
        @Bean
        public Database database() {
            return Database.MYSQL;
        }

        @Override
        @Bean
        public Isolation isolation() {
            return Isolation.READ_COMMITTED;
        }
    }
}
