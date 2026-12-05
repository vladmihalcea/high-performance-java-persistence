--liquibase formatted sql

--changeset hpjp:001-create-post-table
CREATE SEQUENCE post_seq START WITH 1 INCREMENT BY 50;

CREATE TABLE post (
    id    BIGINT       NOT NULL,
    title VARCHAR(255) NOT NULL,
    CONSTRAINT pk_post PRIMARY KEY (id)
);
--rollback DROP TABLE post; DROP SEQUENCE post_seq;
