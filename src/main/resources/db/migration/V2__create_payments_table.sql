CREATE TABLE IF NOT EXISTS payments (
    id             BIGSERIAL PRIMARY KEY,
    permit_id      BIGINT NOT NULL REFERENCES permits(id),
    transaction_id VARCHAR(255) NOT NULL,
    status         VARCHAR(50)  NOT NULL,
    paid_at        TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
