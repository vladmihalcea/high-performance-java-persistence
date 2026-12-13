package com.vladmihalcea.hpjp.spring.multitenancy.domain;

import jakarta.persistence.*;

/**
 * @author Vlad Mihalcea
 */
@Entity
@Table(
    name = "post",
    indexes = @Index(
        name = "idx_post_tenant_id",
        columnList = "tenant_id"
    )
)
public class Post extends TenantAware<Post> {

    @Id
    @GeneratedValue
    private Long id;

    @Column(length = 100)
    private String title;

    public Long getId() {
        return id;
    }

    public Post setId(Long id) {
        this.id = id;
        return this;
    }

    public String getTitle() {
        return title;
    }

    public Post setTitle(String title) {
        this.title = title;
        return this;
    }
}
