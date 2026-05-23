CREATE SEQUENCE IF NOT EXISTS car_rental.payments_id_seq
    START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;

CREATE TABLE IF NOT EXISTS car_rental.payments (
    id           BIGINT        NOT NULL DEFAULT nextval('car_rental.payments_id_seq'),
    contract_id  BIGINT        NOT NULL,
    amount       NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    currency     VARCHAR(3)    NOT NULL DEFAULT 'RUB',
    status       VARCHAR(20)   NOT NULL DEFAULT 'PENDING',
    external_id  VARCHAR(255)  NULL,
    processed_at TIMESTAMPTZ   NULL,
    refunded_at  TIMESTAMPTZ   NULL,
    created_at   TIMESTAMPTZ   NOT NULL DEFAULT now(),

    CONSTRAINT pk_payments PRIMARY KEY (id),
    CONSTRAINT uq_payments_external_id UNIQUE (external_id)
);

CREATE INDEX idx_payments_contract_id ON car_rental.payments (contract_id);

-- One successful payment per contract
CREATE UNIQUE INDEX uq_payments_processed_contract
    ON car_rental.payments (contract_id) WHERE status = 'PROCESSED';
