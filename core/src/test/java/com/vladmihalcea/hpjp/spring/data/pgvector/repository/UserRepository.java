package com.vladmihalcea.hpjp.spring.data.pgvector.repository;

import com.vladmihalcea.hpjp.spring.data.pgvector.domain.User;
import io.hypersistence.utils.spring.repository.BaseJpaRepository;
import org.springframework.stereotype.Repository;

/**
 * @author Vlad Mihalcea
 */
@Repository
public interface UserRepository extends BaseJpaRepository<User, Long> {

}
