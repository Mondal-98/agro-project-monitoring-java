CREATE TABLE project_timelines (
    project_id CHAR(36) PRIMARY KEY,
    work_order_start_date DATE,
    expected_completion_date DATE,
    actual_completion_date DATE,
    progress_as_of_date DATE,
    physical_progress DECIMAL(5,2) CHECK (physical_progress BETWEEN 0 AND 100),
    financial_progress DECIMAL(5,2) CHECK (financial_progress BETWEEN 0 AND 100),
    project_status VARCHAR(20),
    reporting_frequency VARCHAR(20),
    CONSTRAINT fk_project_timelines_project FOREIGN KEY (project_id) REFERENCES projects(id)
);
