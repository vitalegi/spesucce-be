CREATE TABLE board
(
    id         BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    name       VARCHAR(100) NOT NULL,
    currency   CHAR(3)      NOT NULL,
    created_at TIMESTAMPTZ  NOT NULL DEFAULT now(),
    deleted_at TIMESTAMPTZ
);

CREATE TABLE board_member
(
    board_id  BIGINT      NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    user_id   BIGINT      NOT NULL REFERENCES app_user (id),
    role      VARCHAR(10) NOT NULL CHECK (role IN ('OWNER', 'MEMBER')),
    joined_at TIMESTAMPTZ NOT NULL DEFAULT now(),
    PRIMARY KEY (board_id, user_id)
);

CREATE INDEX board_member_user_idx ON board_member (user_id);
