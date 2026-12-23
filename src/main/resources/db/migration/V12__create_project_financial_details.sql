CREATE TABLE project_financial_details (
    project_id CHAR(36) PRIMARY KEY,
    sanctioned_amount DECIMAL(19,2) CHECK (sanctioned_amount >= 0),
    work_order_value DECIMAL(19,2) CHECK (work_order_value >= 0),
    received_funds DECIMAL(19,2) CHECK (received_funds >= 0),
    initial_expenditure DECIMAL(19,2) CHECK (initial_expenditure >= 0),
    sanction_order_number VARCHAR(100),
    sanction_order_date DATE,
    CONSTRAINT fk_project_financial_project FOREIGN KEY (project_id) REFERENCES projects(id)
);
