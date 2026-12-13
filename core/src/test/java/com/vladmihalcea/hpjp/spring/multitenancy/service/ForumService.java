package com.vladmihalcea.hpjp.spring.multitenancy.service;

import com.vladmihalcea.hpjp.spring.multitenancy.domain.Post;
import com.vladmihalcea.hpjp.spring.multitenancy.domain.PostComment;
import com.vladmihalcea.hpjp.spring.multitenancy.repository.PostCommentRepository;
import com.vladmihalcea.hpjp.spring.multitenancy.repository.PostRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.List;

/**
 * @author Vlad Mihalcea
 */
@Service
@Transactional(readOnly = true)
public class ForumService {

    private final PostRepository postRepository;

    private final PostCommentRepository postCommentRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public ForumService(
            PostRepository postRepository,
            PostCommentRepository postCommentRepository) {
        this.postRepository = postRepository;
        this.postCommentRepository = postCommentRepository;
    }

    @Transactional
    public Post createPost(String title, String... reviews) {
        Post post = postRepository.persist(
            new Post().setTitle(title)
        );
        postCommentRepository.persistAll(
            Arrays.stream(reviews)
                .map(review -> new PostComment()
                    .setReview(review)
                    .setPost(post)
                )
                .toList()
        );
        return post;
    }

    @Transactional
    public Post createPost(Post post) {
        return postRepository.persist(post);
    }

    public Post findPostById(Long id) {
        return postRepository.findById(id).orElse(null);
    }

    public List<Post> findAllPosts() {
        return postRepository.findAllPosts();
    }

    public long countPosts() {
        return postRepository.count();
    }

    public List<PostComment> findAllPostComments() {
        return postCommentRepository.findAllWithPost();
    }

    @Transactional
    public int updatePostTitle(Long id, String title) {
        return postRepository.updateTitle(id, title);
    }

    /**
     * Native SQL queries are not filtered by Hibernate,
     * so the tenant identifier must be provided explicitly.
     */
    public long countPostsUsingNativeSql() {
        return ((Number) entityManager.createNativeQuery("""
            SELECT count(*)
            FROM post
            """)
            .getSingleResult()
        ).longValue();
    }
}
