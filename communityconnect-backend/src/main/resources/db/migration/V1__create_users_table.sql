CREATE TABLE users (
                       id BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
                       first_name VARCHAR(100) NOT NULL,
                       last_name VARCHAR(100) NOT NULL,
                       email VARCHAR(255) NOT NULL,
                       phone_number VARCHAR(20),
                       password_hash VARCHAR(255) NOT NULL,
                       role VARCHAR(20) NOT NULL DEFAULT 'RESIDENT',
                       created_at TIMESTAMP WITH TIME ZONE NOT NULL DEFAULT CURRENT_TIMESTAMP,

                       --CONSTRAINT uk_users_email UNIQUE (email),
                       CONSTRAINT uk_users_phone UNIQUE (phone_number),
                       CONSTRAINT chk_users_role
                           CHECK (role IN ('RESIDENT', 'ADMIN'))
);

CREATE UNIQUE INDEX idx_users_email_lower
    ON users (LOWER(email));