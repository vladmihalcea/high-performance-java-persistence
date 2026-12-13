package com.vladmihalcea.hpjp.spring.multitenancy.config;

import com.vladmihalcea.hpjp.spring.data.base.config.SpringDataJPABaseConfiguration;
import com.vladmihalcea.hpjp.spring.multitenancy.domain.Post;
import com.vladmihalcea.hpjp.spring.multitenancy.util.TenantContext;
import io.hypersistence.utils.spring.repository.BaseJpaRepositoryImpl;
import org.hibernate.cfg.AvailableSettings;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.util.Properties;

/**
 * @author Vlad Mihalcea
 */
@ComponentScan(
    basePackages = {
        "com.vladmihalcea.hpjp.spring.multitenancy.service"
    }
)
@EnableJpaRepositories(
    basePackages = "com.vladmihalcea.hpjp.spring.multitenancy.repository",
    repositoryBaseClass = BaseJpaRepositoryImpl.class
)
public class SpringColumnMultitenancyConfiguration extends SpringDataJPABaseConfiguration {

    @Override
    protected String packageToScan() {
        return Post.class.getPackageName();
    }

    @Override
    protected void additionalProperties(Properties properties) {
        super.additionalProperties(properties);
        //Unlike the schema or catalog-based multitenancy,
        //the column-based one requires no MultiTenantConnectionProvider
        properties.put(
            AvailableSettings.MULTI_TENANT_IDENTIFIER_RESOLVER,
            new TenantContext.TenantIdentifierResolver()
        );
        properties.put(AvailableSettings.ORDER_INSERTS, "true");
        //The Hikari auto-commit mode is disabled by the base configuration,
        //so the connection acquisition can be delayed until the first SQL statement
        properties.put(AvailableSettings.CONNECTION_PROVIDER_DISABLES_AUTOCOMMIT, "true");
    }
}
