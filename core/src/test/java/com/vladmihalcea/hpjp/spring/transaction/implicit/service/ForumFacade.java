package com.vladmihalcea.hpjp.spring.transaction.implicit.service;

import org.springframework.stereotype.Service;

/**
 * The service the test calls. It is intentionally not annotated with
 * {@code @Transactional}, so there is no Spring transaction spanning
 * the A, B, and C calls.
 *
 * @author Vlad Mihalcea
 */
@Service
public class ForumFacade {

    private final PostReadService postReadService;

    private final PostWriteService postWriteService;

    public ForumFacade(
            PostReadService postReadService,
            PostWriteService postWriteService) {
        this.postReadService = postReadService;
        this.postWriteService = postWriteService;
    }

    public TitleReads readUpdateReadUsingTransactionalReads(Long postId, String newTitle) {
        TitleRead before = postReadService.findTitle(postId);
        postWriteService.updateTitle(postId, newTitle);
        TitleRead after = postReadService.findTitle(postId);
        return new TitleReads(before, after);
    }

    public TitleReads readUpdateReadUsingNonTransactionalReads(Long postId, String newTitle) {
        TitleRead before = postReadService.findTitleWithoutTransaction(postId);
        postWriteService.updateTitle(postId, newTitle);
        TitleRead after = postReadService.findTitleWithoutTransaction(postId);
        return new TitleReads(before, after);
    }

    public record TitleReads(TitleRead before, TitleRead after) {
    }
}
