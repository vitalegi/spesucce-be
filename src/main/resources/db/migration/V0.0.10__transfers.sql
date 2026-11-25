CREATE TABLE transfer
(
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id        BIGINT         NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    transfer_date   DATE           NOT NULL,
    from_account_id BIGINT         NOT NULL REFERENCES account (id),
    to_account_id   BIGINT         NOT NULL REFERENCES account (id),
    amount          NUMERIC(19, 6) NOT NULL CHECK (amount > 0),
    description     VARCHAR(500),
    created_by      BIGINT         NOT NULL REFERENCES app_user (id),
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_by      BIGINT         NOT NULL REFERENCES app_user (id),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT now(),
    CHECK (from_account_id <> to_account_id)
);

CREATE INDEX transfer_board_date_idx ON transfer (board_id, transfer_date DESC, id DESC);
CREATE INDEX transfer_from_account_idx ON transfer (from_account_id);
CREATE INDEX transfer_to_account_idx ON transfer (to_account_id);
