CREATE TABLE divisions (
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
    CONSTRAINT uk_divisions_code UNIQUE (code),
    CONSTRAINT uk_divisions_name UNIQUE (name),
    CONSTRAINT fk_divisions_creator FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT fk_divisions_editor FOREIGN KEY (updated_by) REFERENCES users(id),
    INDEX idx_divisions_active_name (is_active, name)
);
