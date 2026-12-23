CREATE TABLE project_locations (
    project_id CHAR(36) NOT NULL,
    location_index INT NOT NULL,
    state VARCHAR(100),
    district VARCHAR(100),
    block VARCHAR(150),
    municipality VARCHAR(150),
    panchayat_samity VARCHAR(150),
    gram_panchayat VARCHAR(150),
    village VARCHAR(150),
    site_name VARCHAR(255),
    pin_code VARCHAR(6),
    latitude DECIMAL(10,7),
    longitude DECIMAL(10,7),
    is_primary BIT(1) NOT NULL DEFAULT b'0',
    PRIMARY KEY (project_id, location_index),
    CONSTRAINT fk_project_locations_project FOREIGN KEY (project_id) REFERENCES projects(id),
    CONSTRAINT chk_project_locations_coordinates CHECK (
        (latitude IS NULL AND longitude IS NULL) OR
        (latitude IS NOT NULL AND longitude IS NOT NULL
            AND latitude BETWEEN -90 AND 90 AND longitude BETWEEN -180 AND 180)
    )
);
