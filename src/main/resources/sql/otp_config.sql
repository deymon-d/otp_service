CREATE TABLE IF NOT EXISTS otp_config (
    id SERIAL PRIMARY KEY,
    lifetime_seconds INTEGER NOT NULL DEFAULT 300,
    code_length INTEGER NOT NULL DEFAULT 6,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

INSERT INTO otp_config (lifetime_seconds, code_length) VALUES (300, 6);
