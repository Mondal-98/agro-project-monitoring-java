CREATE TABLE users (
                       id CHAR(36) NOT NULL,
                       version BIGINT NOT NULL DEFAULT 0,

                       full_name VARCHAR(150) NOT NULL,
                       mobile_number VARCHAR(10) NOT NULL,
                       employee_code VARCHAR(50) NOT NULL,

                       role VARCHAR(30) NOT NULL,
                       status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                       department_id CHAR(36) NULL,
                       created_by_user_id CHAR(36) NULL,

                       last_login_at DATETIME(6) NULL,
                       failed_login_attempts INT NOT NULL DEFAULT 0,
                       locked_until DATETIME(6) NULL,
                       mobile_verified BIT(1) NOT NULL DEFAULT b'0',

                       created_at DATETIME(6) NOT NULL,
                       updated_at DATETIME(6) NOT NULL,

                       CONSTRAINT pk_users
                           PRIMARY KEY (id),

                       CONSTRAINT uk_users_mobile_number
                           UNIQUE (mobile_number),

                       CONSTRAINT uk_users_employee_code
                           UNIQUE (employee_code),

                       CONSTRAINT fk_users_department
                           FOREIGN KEY (department_id)
                               REFERENCES departments (id)
);

CREATE INDEX idx_users_role
    ON users (role);

CREATE INDEX idx_users_status
    ON users (status);

CREATE INDEX idx_users_department_id
    ON users (department_id);

CREATE INDEX idx_users_created_by_user_id
    ON users (created_by_user_id);