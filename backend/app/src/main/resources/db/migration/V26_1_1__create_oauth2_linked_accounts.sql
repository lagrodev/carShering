-- OAuth2 linked accounts: maps external provider identities to internal clients.
-- One client may link multiple providers (github, google, …).

CREATE SEQUENCE IF NOT EXISTS car_rental.oauth2_linked_accounts_id_seq
    START WITH 1 INCREMENT BY 1 NO MINVALUE NO MAXVALUE CACHE 1;

CREATE TABLE IF NOT EXISTS car_rental.oauth2_linked_accounts (
    id               BIGINT      NOT NULL DEFAULT nextval('car_rental.oauth2_linked_accounts_id_seq'),
    client_id        BIGINT      NOT NULL,
    provider         VARCHAR(50) NOT NULL,   -- 'github', 'google', etc.
    provider_id      VARCHAR(255) NOT NULL,  -- immutable numeric/opaque ID from provider
    provider_email   VARCHAR(255),           -- email as reported by provider at link time
    provider_username VARCHAR(255),          -- login/username at link time (may change)
    created_at       TIMESTAMPTZ NOT NULL DEFAULT now(),

    CONSTRAINT pk_oauth2_linked_accounts PRIMARY KEY (id),
    CONSTRAINT uq_oauth2_provider_provider_id UNIQUE (provider, provider_id)
);

CREATE INDEX idx_oauth2_linked_accounts_client_id
    ON car_rental.oauth2_linked_accounts (client_id);
