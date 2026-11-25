package com.vladmihalcea.hpjp.spring.data.pgvector.domain;

import io.hypersistence.utils.hibernate.type.basic.PostgreSQLVectorType;
import jakarta.persistence.*;
import org.hibernate.annotations.Type;

/**
 * @author Vlad Mihalcea
 */
@Entity
@Table(name = "post_comments")
public class PostComment {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "post_id")
    private Post post;

    @Column(length = 250)
    private String review;

    @Type(PostgreSQLVectorType.class)
    @Column(columnDefinition = "vector(1024)")
    private float[] embedding;

    public Long getId() {
        return id;
    }

    public PostComment setId(Long id) {
        this.id = id;
        return this;
    }

    public Post getPost() {
        return post;
    }

    public PostComment setPost(Post post) {
        this.post = post;
        return this;
    }

    public String getReview() {
        return review;
    }

    public PostComment setReview(String review) {
        this.review = review;
        return this;
    }

    public float[] getEmbedding() {
        return embedding;
    }

    public PostComment setEmbedding(float[] embedding) {
        this.embedding = embedding;
        return this;
    }
}
