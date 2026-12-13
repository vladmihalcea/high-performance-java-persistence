package com.vladmihalcea.hpjp.spring.multitenancy.repository;

import com.vladmihalcea.hpjp.spring.multitenancy.domain.PostComment;
import io.hypersistence.utils.spring.repository.BaseJpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * @author Vlad Mihalcea
 */
@Repository
public interface PostCommentRepository extends BaseJpaRepository<PostComment, Long> {

    @Query("""
        select pc
        from PostComment pc
        join fetch pc.post p
        order by pc.id
        """)
    List<PostComment> findAllWithPost();
}
