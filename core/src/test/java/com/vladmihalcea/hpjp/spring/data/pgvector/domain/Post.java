package com.vladmihalcea.hpjp.spring.data.pgvector.domain;

import io.hypersistence.utils.hibernate.type.basic.PostgreSQLVectorType;
import jakarta.persistence.*;
import org.hibernate.annotations.Type;

import java.util.HashSet;
import java.util.Set;

/**
 * @author Vlad Mihalcea
 */
@Entity
@Table(name = "posts")
public class Post {

    @Id
    private Long id;

    @Column(length = 100)
    private String title;

    @Column(columnDefinition = "text")
    private String content;

    @Type(PostgreSQLVectorType.class)
    @Column(columnDefinition = "vector(1024)")
    private float[] embedding;

    @ManyToMany
    @JoinTable(
        name = "post_tags",
        joinColumns = @JoinColumn(name = "post_id"),
        inverseJoinColumns = @JoinColumn(name = "tag_id")
    )
    private Set<Tag> tags = new HashSet<>();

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

    public String getContent() {
        return content;
    }

    public Post setContent(String content) {
        this.content = content;
        return this;
    }

    public float[] getEmbedding() {
        return embedding;
    }

    public Post setEmbedding(float[] embedding) {
        this.embedding = embedding;
        return this;
    }

    public Set<Tag> getTags() {
        return tags;
    }

    public Post addTag(Tag tag) {
        tags.add(tag);
        return this;
    }
}
