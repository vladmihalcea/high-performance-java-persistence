package com.vladmihalcea.hpjp.spring.multitenancy.domain;

import jakarta.persistence.Column;
import jakarta.persistence.MappedSuperclass;
import org.hibernate.annotations.TenantId;

/**
 * The {@link TenantId} column is set automatically by Hibernate
 * when persisting an entity, and it's used to filter all the entity queries
 * by the tenant identifier of the current Session.
 *
 * @author Vlad Mihalcea
 */
@MappedSuperclass
public abstract class TenantAware<T extends TenantAware<T>> {

    @TenantId
    @Column(name = "tenant_id", length = 20)
    private String tenantId;

    public String getTenantId() {
        return tenantId;
    }

    @SuppressWarnings("unchecked")
    public T setTenantId(String tenantId) {
        this.tenantId = tenantId;
        return (T) this;
    }
}
