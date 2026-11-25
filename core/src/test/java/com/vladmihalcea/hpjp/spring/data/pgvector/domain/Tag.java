package com.vladmihalcea.hpjp.spring.data.pgvector.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.NaturalId;

import java.util.Objects;

/**
 * @author Vlad Mihalcea
 */
@Entity
@Table(name = "tags")
public class Tag {

    @Id
    @GeneratedValue
    private Long id;

    @NaturalId
    @Column(length = 40)
    private String name;

    public Long getId() {
        return id;
    }

    public Tag setId(Long id) {
        this.id = id;
        return this;
    }

    public String getName() {
        return name;
    }

    public Tag setName(String name) {
        this.name = name;
        return this;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Tag)) return false;
        Tag tag = (Tag) o;
        return Objects.equals(name, tag.getName());
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }
}
