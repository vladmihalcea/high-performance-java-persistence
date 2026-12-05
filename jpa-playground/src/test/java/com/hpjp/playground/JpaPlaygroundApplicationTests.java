package com.hpjp.playground;

import static org.assertj.core.api.Assertions.assertThat;

import com.hpjp.playground.domain.Post;
import com.hpjp.playground.domain.PostRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

/**
 * Nécessite la base démarrée : docker compose up -d
 */
@SpringBootTest
@Transactional
class JpaPlaygroundApplicationTests {

    @Autowired
    private PostRepository postRepository;

    @Test
    void saveAndFindPost() {
        Post post = postRepository.saveAndFlush(new Post("High-Performance Java Persistence"));

        assertThat(postRepository.findById(post.getId()))
            .get()
            .extracting(Post::getTitle)
            .isEqualTo("High-Performance Java Persistence");
    }
}
