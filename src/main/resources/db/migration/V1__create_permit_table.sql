CREATE TABLE IF NOT EXISTS permits (
    id              BIGSERIAL PRIMARY KEY,
    applicant_name  VARCHAR(255) NOT NULL,
    description     TEXT,
    status          VARCHAR(50),
    created_at      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
