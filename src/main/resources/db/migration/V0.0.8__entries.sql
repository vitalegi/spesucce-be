CREATE TABLE entry
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id    BIGINT         NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    entry_date  DATE           NOT NULL,
    account_id  BIGINT         NOT NULL REFERENCES account (id),
    category_id BIGINT         NOT NULL REFERENCES category (id),
    amount      NUMERIC(19, 2) NOT NULL CHECK (amount > 0),
    description VARCHAR(500),
    created_by  BIGINT         NOT NULL REFERENCES app_user (id),
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_by  BIGINT         NOT NULL REFERENCES app_user (id),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX entry_board_date_idx ON entry (board_id, entry_date DESC, id DESC);
CREATE INDEX entry_account_idx ON entry (account_id);
CREATE INDEX entry_category_idx ON entry (category_id);

CREATE TABLE entry_tag
(
    entry_id BIGINT NOT NULL REFERENCES entry (id) ON DELETE CASCADE,
    tag_id   BIGINT NOT NULL REFERENCES tag (id) ON DELETE CASCADE,
    PRIMARY KEY (entry_id, tag_id)
);

CREATE INDEX entry_tag_tag_idx ON entry_tag (tag_id);
