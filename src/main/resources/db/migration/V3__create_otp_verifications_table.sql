CREATE TABLE otp_verifications (
                                   id CHAR(36) NOT NULL,
                                   version BIGINT NOT NULL DEFAULT 0,

                                   user_id CHAR(36) NOT NULL,
                                   otp_hash VARCHAR(64) NOT NULL,

                                   purpose VARCHAR(30) NOT NULL,
                                   status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE',

                                   attempt_count INT NOT NULL DEFAULT 0,
                                   max_attempts INT NOT NULL DEFAULT 5,

                                   expires_at DATETIME(6) NOT NULL,
                                   resend_available_at DATETIME(6) NOT NULL,
                                   verified_at DATETIME(6) NULL,

                                   requested_ip VARCHAR(45) NULL,
                                   user_agent VARCHAR(500) NULL,

                                   created_at DATETIME(6) NOT NULL,
                                   updated_at DATETIME(6) NOT NULL,

                                   CONSTRAINT pk_otp_verifications
                                       PRIMARY KEY (id),

                                   CONSTRAINT fk_otp_verifications_user
                                       FOREIGN KEY (user_id)
                                           REFERENCES users (id)
);

CREATE INDEX idx_otp_user_id
    ON otp_verifications (user_id);

CREATE INDEX idx_otp_user_purpose_status
    ON otp_verifications (
                          user_id,
                          purpose,
                          status
        );

CREATE INDEX idx_otp_expires_at
    ON otp_verifications (expires_at);

CREATE INDEX idx_otp_created_at
    ON otp_verifications (created_at);