--liquibase formatted sql

--changeset hpjp:002-create-diagram-grid-layout-json-table
CREATE TABLE diagram_grid_layout_json (
    id     UUID  NOT NULL,
    layout JSONB NOT NULL,
    CONSTRAINT pk_diagram_grid_layout_json PRIMARY KEY (id)
);
--rollback DROP TABLE diagram_grid_layout_json;
