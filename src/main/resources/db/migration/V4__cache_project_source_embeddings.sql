CREATE TABLE rag_source_embedding (
    project_id bigint NOT NULL REFERENCES project(project_id) ON DELETE CASCADE,
    source_id varchar(100) NOT NULL,
    embedding_model varchar(100) NOT NULL,
    content_hash char(64) NOT NULL,
    embedding text NOT NULL,
    PRIMARY KEY (project_id, source_id, embedding_model)
);
