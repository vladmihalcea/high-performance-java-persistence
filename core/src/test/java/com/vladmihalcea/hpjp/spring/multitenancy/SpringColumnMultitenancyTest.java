package com.vladmihalcea.hpjp.spring.multitenancy;

import com.vladmihalcea.hpjp.spring.common.AbstractSpringTest;
import com.vladmihalcea.hpjp.spring.multitenancy.config.SpringColumnMultitenancyConfiguration;
import com.vladmihalcea.hpjp.spring.multitenancy.domain.Post;
import com.vladmihalcea.hpjp.spring.multitenancy.domain.PostComment;
import com.vladmihalcea.hpjp.spring.multitenancy.service.ForumService;
import com.vladmihalcea.hpjp.spring.multitenancy.util.TenantContext;
import org.hibernate.PropertyValueException;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.ContextConfiguration;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Column-based multitenancy using the Hibernate {@link org.hibernate.annotations.TenantId} mapping.
 *
 * @author Vlad Mihalcea
 */
@ContextConfiguration(classes = SpringColumnMultitenancyConfiguration.class)
public class SpringColumnMultitenancyTest extends AbstractSpringTest {

    public static final String EUROPE = "europe";
    public static final String ASIA = "asia";

    @Autowired
    private ForumService forumService;

    @Override
    protected Class<?>[] entities() {
        return new Class[]{
            PostComment.class,
            Post.class
        };
    }

    /**
     * The test data cleanup must remove the records of all tenants,
     * so it runs using the root tenant.
     */
    @Override
    @BeforeEach
    public void init() {
        TenantContext.setTenant(TenantContext.ROOT_TENANT);
        try {
            super.init();
        } finally {
            TenantContext.reset();
        }
    }

    @AfterEach
    public void destroy() {
        TenantContext.reset();
    }

    @Test
    public void test() {
        TenantContext.setTenant(EUROPE);
        Post europePost = forumService.createPost(
            "High-Performance Java Persistence",
            "Best book on JPA and Hibernate!",
            "A must-read for every Java developer!"
        );
        assertEquals(EUROPE, europePost.getTenantId());

        TenantContext.setTenant(ASIA);
        Post asiaPost = forumService.createPost(
            "High-Performance SQL",
            "Great SQL tips!"
        );
        assertEquals(ASIA, asiaPost.getTenantId());

        TenantContext.setTenant(EUROPE);
        List<Post> posts = forumService.findAllPosts();
        assertEquals(1, posts.size());
        assertEquals(europePost.getId(), posts.get(0).getId());
        assertEquals(1, forumService.countPosts());

        List<PostComment> comments = forumService.findAllPostComments();
        assertEquals(2, comments.size());
        assertTrue(comments.stream().allMatch(comment -> EUROPE.equals(comment.getTenantId())));

        //Loading by id and bulk updates are filtered by the tenant identifier as well
        assertNull(forumService.findPostById(asiaPost.getId()));
        assertEquals(0, forumService.updatePostTitle(asiaPost.getId(), "Hijacked!"));

        //Native SQL queries are not filtered by the tenant identifier
        assertEquals(2, forumService.countPostsUsingNativeSql());

        TenantContext.setTenant(ASIA);
        posts = forumService.findAllPosts();
        assertEquals(1, posts.size());
        assertEquals("High-Performance SQL", posts.get(0).getTitle());
        assertEquals(1, forumService.findAllPostComments().size());

        //The root tenant can see the data of all tenants
        TenantContext.setTenant(TenantContext.ROOT_TENANT);
        assertEquals(2, forumService.findAllPosts().size());
        assertEquals(3, forumService.findAllPostComments().size());
    }

    @Test
    public void testPersistEntityOfAnotherTenant() {
        TenantContext.setTenant(EUROPE);

        DataIntegrityViolationException exception = assertThrows(
            DataIntegrityViolationException.class,
            () -> forumService.createPost(
                new Post()
                    .setTitle("High-Performance Java Persistence")
                    .setTenantId(ASIA)
            )
        );
        assertInstanceOf(PropertyValueException.class, exception.getCause());
        LOGGER.info("Cannot persist an entity of another tenant: {}", exception.getMessage());
    }

    @Test
    public void testMissingTenant() {
        TenantContext.setTenant(EUROPE);
        forumService.createPost("High-Performance Java Persistence");
        TenantContext.reset();

        //Without a tenant, the unknown tenant is used, which owns no data
        assertTrue(forumService.findAllPosts().isEmpty());
        assertEquals(0, forumService.countPosts());
    }
}
