CREATE TABLE project_document_files (
    id CHAR(36) PRIMARY KEY,
    content LONGBLOB NOT NULL
);

CREATE TABLE project_documents (
    project_id CHAR(36) NOT NULL,
    document_index INT NOT NULL,
    document_id CHAR(36) NOT NULL,
    document_type_id CHAR(36) NOT NULL,
    title VARCHAR(255) NOT NULL,
    memo VARCHAR(150),
    document_date DATE,
    sanction_order BIT(1) NOT NULL,
    file_name VARCHAR(255) NOT NULL,
    media_type VARCHAR(150) NOT NULL,
    size_bytes BIGINT NOT NULL,
    uploaded_by CHAR(36) NOT NULL,
    uploaded_at DATETIME(6) NOT NULL,
    PRIMARY KEY (project_id, document_index),
    CONSTRAINT fk_document_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_document_file FOREIGN KEY (document_id) REFERENCES project_document_files(id),
    CONSTRAINT fk_document_type FOREIGN KEY (document_type_id) REFERENCES document_types(id),
    CONSTRAINT fk_document_uploader FOREIGN KEY (uploaded_by) REFERENCES users(id)
);
