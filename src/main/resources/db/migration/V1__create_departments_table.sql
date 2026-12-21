CREATE TABLE departments (
                             id CHAR(36) NOT NULL,
                             version BIGINT NOT NULL DEFAULT 0,

                             code VARCHAR(20) NOT NULL,
                             name VARCHAR(150) NOT NULL,
                             description VARCHAR(500) NULL,
                             is_active BIT(1) NOT NULL DEFAULT b'1',

                             created_at DATETIME(6) NOT NULL,
                             updated_at DATETIME(6) NOT NULL,

                             CONSTRAINT pk_departments
                                 PRIMARY KEY (id),

                             CONSTRAINT uk_departments_code
                                 UNIQUE (code)
);

CREATE INDEX idx_departments_is_active
    ON departments (is_active);

CREATE INDEX idx_departments_name
    ON departments (name);