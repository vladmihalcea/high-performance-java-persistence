package com.vladmihalcea.hpjp.spring.transaction.implicit.service;

/**
 * The post title visible to a read, along with the id of the database session
 * (the physical connection) that executed the read.
 *
 * @author Vlad Mihalcea
 */
public record TitleRead(String title, long sessionId) {
}
