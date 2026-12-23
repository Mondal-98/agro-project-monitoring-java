CREATE TABLE project_activity (
    project_id CHAR(36) NOT NULL,
    activity_index INT NOT NULL,
    action_type VARCHAR(30) NOT NULL,
    actor_id CHAR(36) NOT NULL,
    actor_role VARCHAR(20) NOT NULL,
    occurred_at DATETIME(6) NOT NULL,
    note VARCHAR(2000),
    requirement_text VARCHAR(2000),
    physical_progress DECIMAL(5,2),
    progress_date DATE,
    request_id CHAR(36),
    original_date DATE,
    requested_date DATE,
    next_role VARCHAR(20),
    PRIMARY KEY (project_id, activity_index),
    CONSTRAINT fk_activity_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_activity_actor FOREIGN KEY (actor_id) REFERENCES users(id)
);

CREATE TABLE project_update_audit (
    audit_id BIGINT AUTO_INCREMENT PRIMARY KEY,
    project_id CHAR(36) NOT NULL,
    project_version BIGINT NOT NULL,
    actor_id CHAR(36) NOT NULL,
    actor_role VARCHAR(20) NOT NULL,
    section_name VARCHAR(40) NOT NULL,
    changed_at DATETIME(6) NOT NULL,
    before_json LONGTEXT NOT NULL,
    after_json LONGTEXT NOT NULL,
    INDEX idx_update_history (project_id, audit_id),
    CONSTRAINT fk_update_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_update_actor FOREIGN KEY (actor_id) REFERENCES users(id)
);
