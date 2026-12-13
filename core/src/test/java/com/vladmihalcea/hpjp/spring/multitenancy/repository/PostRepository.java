package com.vladmihalcea.hpjp.spring.multitenancy.repository;

import com.vladmihalcea.hpjp.spring.multitenancy.domain.Post;
import io.hypersistence.utils.spring.repository.BaseJpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author Vlad Mihalcea
 */
@Repository
public interface PostRepository extends BaseJpaRepository<Post, Long> {

    @Query("""
        select p
        from Post p
        order by p.id
        """)
    List<Post> findAllPosts();

    @Modifying
    @Query("""
        update Post
        set title = :title
        where id = :id
        """)
    int updateTitle(@Param("id") Long id, @Param("title") String title);
}
