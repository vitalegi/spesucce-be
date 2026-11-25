CREATE TABLE account
(
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id        BIGINT         NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    name            VARCHAR(100)   NOT NULL,
    initial_balance NUMERIC(19, 2) NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE UNIQUE INDEX account_board_name_uq ON account (board_id, lower(name));

CREATE TABLE favourite_account
(
    board_id   BIGINT NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    user_id    BIGINT NOT NULL REFERENCES app_user (id),
    account_id BIGINT NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    PRIMARY KEY (board_id, user_id)
);
