CREATE TABLE board_invite
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id    BIGINT       NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    token       VARCHAR(64)  NOT NULL UNIQUE,
    created_by  BIGINT       NOT NULL REFERENCES app_user (id),
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now(),
    expires_at  TIMESTAMPTZ  NOT NULL,
    accepted_by BIGINT REFERENCES app_user (id),
    accepted_at TIMESTAMPTZ
);
