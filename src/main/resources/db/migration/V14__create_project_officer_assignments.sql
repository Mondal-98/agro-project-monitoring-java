CREATE TABLE project_officer_assignments (
    project_id CHAR(36) NOT NULL,
    change_index INT NOT NULL,
    officer_role VARCHAR(20) NOT NULL,
    officer_id CHAR(36),
    changed_by CHAR(36) NOT NULL,
    changed_at DATETIME(6) NOT NULL,
    PRIMARY KEY (project_id, change_index),
    CONSTRAINT fk_assignment_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT fk_assignment_officer FOREIGN KEY (officer_id) REFERENCES users(id),
    CONSTRAINT fk_assignment_editor FOREIGN KEY (changed_by) REFERENCES users(id),
    CONSTRAINT chk_assignment_role CHECK (officer_role IN ('PROJECT_HEAD', 'EE', 'AE', 'JE'))
);
