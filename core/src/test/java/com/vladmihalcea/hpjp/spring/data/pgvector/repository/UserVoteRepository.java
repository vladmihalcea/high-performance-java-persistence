package com.vladmihalcea.hpjp.spring.data.pgvector.repository;

import com.vladmihalcea.hpjp.spring.data.pgvector.domain.UserVote;
import io.hypersistence.utils.spring.repository.BaseJpaRepository;
import org.springframework.stereotype.Repository;

/**
 * @author Vlad Mihalcea
 */
@Repository
public interface UserVoteRepository extends BaseJpaRepository<UserVote, Long> {

}
