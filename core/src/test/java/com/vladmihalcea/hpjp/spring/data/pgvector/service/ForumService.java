package com.vladmihalcea.hpjp.spring.data.pgvector.service;

import com.vladmihalcea.hpjp.spring.data.pgvector.domain.Post;
import com.vladmihalcea.hpjp.spring.data.pgvector.domain.PostComment;
import com.vladmihalcea.hpjp.spring.data.pgvector.dto.PostSearchResult;
import com.vladmihalcea.hpjp.spring.data.pgvector.repository.PostCommentRepository;
import com.vladmihalcea.hpjp.spring.data.pgvector.repository.PostRepository;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.embedding.EmbeddingModel;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Since the Hikari auto-commit mode is disabled and the
 * {@code hibernate.connection.provider_disables_autocommit} property is enabled,
 * the database connection is acquired when the first SQL statement is executed,
 * not when the transaction starts. Therefore, the {@link EmbeddingModel} calls
 * done prior to executing any SQL statement don't hold a database connection.
 *
 * @author Vlad Mihalcea
 */
@Service
public class ForumService {

    private final PostRepository postRepository;

    private final PostCommentRepository postCommentRepository;

    private final EmbeddingModel embeddingModel;

    private final ChatModel chatModel;

    public ForumService(
            PostRepository postRepository,
            PostCommentRepository postCommentRepository,
            EmbeddingModel embeddingModel,
            ChatModel chatModel) {
        this.postRepository = postRepository;
        this.postCommentRepository = postCommentRepository;
        this.embeddingModel = embeddingModel;
        this.chatModel = chatModel;
    }

    @Transactional
    public List<Post> createPosts(List<Post> posts) {
        List<float[]> embeddings = embeddingModel.embed(
            posts.stream()
                .map(post -> embeddingText(post.getTitle(), post.getContent()))
                .toList()
        );
        for (int i = 0; i < posts.size(); i++) {
            posts.get(i).setEmbedding(embeddings.get(i));
        }
        return postRepository.persistAll(posts);
    }

    @Transactional
    public List<PostComment> createComments(List<PostComment> comments) {
        List<float[]> embeddings = embeddingModel.embed(
            comments.stream()
                .map(PostComment::getReview)
                .toList()
        );
        for (int i = 0; i < comments.size(); i++) {
            comments.get(i).setEmbedding(embeddings.get(i));
        }
        return postCommentRepository.persistAll(comments);
    }

    @Transactional
    public void updatePost(Long postId, String title, String content) {
        float[] embedding = embeddingModel.embed(embeddingText(title, content));

        postRepository.findById(postId).orElseThrow()
            .setTitle(title)
            .setContent(content)
            .setEmbedding(embedding);
    }

    public List<PostSearchResult> findSimilarPosts(String query, int limit) {
        return postRepository.findMostSimilar(
            embeddingModel.embed(query),
            limit
        );
    }

    public List<PostSearchResult> findSimilarPosts(String query, String tag, int limit) {
        return postRepository.findMostSimilarByTag(
            embeddingModel.embed(query),
            tag,
            limit
        );
    }

    public List<PostSearchResult> findRecommendedPosts(Long userId, int limit) {
        return postRepository.findRecommendedForUser(userId, limit);
    }

    /**
     * Retrieval-Augmented Generation (RAG): fetch the most relevant posts
     * from PostgreSQL and pass them as context to the chat model.
     */
    public String answer(String question) {
        String context = findSimilarPosts(question, 3)
            .stream()
            .map(post -> """
                Title: %s
                Content: %s
                """.formatted(post.title(), post.content())
            )
            .collect(Collectors.joining(System.lineSeparator()));

        return chatModel.call(
            new SystemMessage("""
                You are the assistant of a blog about Java data access and database performance.
                Answer the question in at most three sentences, using only the following blog posts,
                and mention the title of the blog post you used to answer the question.

                %s
                """.formatted(context)
            ),
            new UserMessage(question)
        );
    }

    private String embeddingText(String title, String content) {
        return title + System.lineSeparator() + content;
    }
}
