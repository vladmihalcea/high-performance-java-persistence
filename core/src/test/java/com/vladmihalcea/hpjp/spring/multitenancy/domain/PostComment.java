package com.vladmihalcea.hpjp.spring.multitenancy.domain;

import jakarta.persistence.*;

/**
 * @author Vlad Mihalcea
 */
@Entity
@Table(
    name = "post_comment",
    indexes = @Index(
        name = "idx_post_comment_tenant_id_post_id",
        columnList = "tenant_id, post_id"
    )
)
public class PostComment extends TenantAware<PostComment> {

    @Id
    @GeneratedValue
    private Long id;

    @Column(length = 250)
    private String review;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id")
    private Post post;

    public Long getId() {
        return id;
    }

    public PostComment setId(Long id) {
        this.id = id;
        return this;
    }

    public String getReview() {
        return review;
    }

    public PostComment setReview(String review) {
        this.review = review;
        return this;
    }

    public Post getPost() {
        return post;
    }

    public PostComment setPost(Post post) {
        this.post = post;
        return this;
    }
}
