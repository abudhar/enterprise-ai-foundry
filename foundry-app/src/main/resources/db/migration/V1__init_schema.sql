CREATE TABLE foundry_runs (
    id             UUID PRIMARY KEY,
    request_hash   VARCHAR(64)  NOT NULL UNIQUE,
    title          VARCHAR(160) NOT NULL,
    domain_name    VARCHAR(80)  NOT NULL,
    decision       VARCHAR(40)  NOT NULL,
    risk_score     INT          NOT NULL,
    blocked        BOOLEAN      NOT NULL DEFAULT FALSE,
    targets_csv    VARCHAR(200) NOT NULL,
    created_at     TIMESTAMP    NOT NULL
);

CREATE TABLE foundry_outbox (
    id             UUID PRIMARY KEY,
    aggregate_id   UUID         NOT NULL,
    event_type     VARCHAR(64)  NOT NULL,
    payload        TEXT         NOT NULL,
    status         VARCHAR(24)  NOT NULL,
    created_at     TIMESTAMP    NOT NULL
);

CREATE INDEX idx_foundry_runs_created ON foundry_runs (created_at);
CREATE INDEX idx_foundry_outbox_status ON foundry_outbox (status, created_at);
