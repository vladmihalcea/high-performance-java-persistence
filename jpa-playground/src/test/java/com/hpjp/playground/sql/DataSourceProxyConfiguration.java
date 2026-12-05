package com.hpjp.playground.sql;

import javax.sql.DataSource;
import net.ttddyy.dsproxy.support.ProxyDataSourceBuilder;
import org.springframework.beans.factory.config.BeanPostProcessor;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

/**
 * Enveloppe la DataSource créée par Spring Boot (Hikari) dans un proxy datasource-proxy
 * qui compte les requêtes. À importer dans les tests qui utilisent {@link SQLStatementCountValidator}.
 */
@TestConfiguration(proxyBeanMethods = false)
public class DataSourceProxyConfiguration {

    // Méthode static : un BeanPostProcessor doit être créé avant les autres beans,
    // sans instancier la classe de configuration qui le déclare
    @Bean
    static BeanPostProcessor countingDataSourcePostProcessor() {
        return new BeanPostProcessor() {
            @Override
            public Object postProcessAfterInitialization(Object bean, String beanName) {
                if (bean instanceof DataSource dataSource) {
                    return ProxyDataSourceBuilder.create(dataSource)
                        .name("counting-ds")
                        .countQuery() // alimente QueryCountHolder à chaque requête exécutée
                        .build();
                }
                return bean;
            }
        };
    }
}
