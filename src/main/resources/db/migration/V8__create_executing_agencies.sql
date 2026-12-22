CREATE TABLE executing_agencies (
    id CHAR(36) NOT NULL PRIMARY KEY,
    version BIGINT NOT NULL DEFAULT 0,
    code VARCHAR(20) NOT NULL,
    name VARCHAR(150) NOT NULL,
    description VARCHAR(500),
    is_active BIT(1) NOT NULL DEFAULT b'1',
    created_by CHAR(36) NOT NULL,
    updated_by CHAR(36) NOT NULL,
    created_at DATETIME(6) NOT NULL,
    updated_at DATETIME(6) NOT NULL,
    CONSTRAINT uk_executing_agencies_code UNIQUE (code),
    CONSTRAINT uk_executing_agencies_name UNIQUE (name),
    CONSTRAINT fk_executing_agencies_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_executing_agencies_editor FOREIGN KEY (updated_by) REFERENCES users(id),
    INDEX idx_executing_agencies_active_name (is_active, name)
);
