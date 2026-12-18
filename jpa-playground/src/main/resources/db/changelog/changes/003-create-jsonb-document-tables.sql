--liquibase formatted sql

-- Deux tables identiques : l'une pour l'entité au JSON "mutable" (comportement par défaut
-- d'Hibernate), l'autre pour l'entité marquée @Mutability(Immutability.class).
-- Deux tables séparées pour que le dirty checking de l'une ne pollue pas la mesure de l'autre.

--changeset hpjp:003-create-jsonb-document-tables
CREATE TABLE jsonb_mutable_document (
    id         BIGINT NOT NULL,
    attributes JSONB  NOT NULL,
    CONSTRAINT pk_jsonb_mutable_document PRIMARY KEY (id)
);

CREATE TABLE jsonb_immutable_document (
    id         BIGINT NOT NULL,
    attributes JSONB  NOT NULL,
    CONSTRAINT pk_jsonb_immutable_document PRIMARY KEY (id)
);
--rollback DROP TABLE jsonb_immutable_document; DROP TABLE jsonb_mutable_document;
