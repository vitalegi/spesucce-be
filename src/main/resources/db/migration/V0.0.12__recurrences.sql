-- Ricorrenze di entrate/uscite (BE-15): le occorrenze si calcolano al volo, nessuna tabella di occorrenze o eccezioni.
CREATE TABLE recurrence
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id    BIGINT         NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    frequency   VARCHAR(10)    NOT NULL CHECK (frequency IN ('WEEKLY', 'MONTHLY')),
    start_date  DATE           NOT NULL,
    end_date    DATE CHECK (end_date >= start_date),
    account_id  BIGINT         NOT NULL REFERENCES account (id),
    category_id BIGINT         NOT NULL REFERENCES category (id),
    amount      NUMERIC(19, 6) NOT NULL CHECK (amount > 0),
    description VARCHAR(500),
    created_by  BIGINT         NOT NULL REFERENCES app_user (id),
    created_at  TIMESTAMPTZ    NOT NULL DEFAULT now(),
    updated_by  BIGINT         NOT NULL REFERENCES app_user (id),
    updated_at  TIMESTAMPTZ    NOT NULL DEFAULT now()
);

CREATE INDEX recurrence_board_idx ON recurrence (board_id);
CREATE INDEX recurrence_account_idx ON recurrence (account_id);
CREATE INDEX recurrence_category_idx ON recurrence (category_id);

CREATE TABLE recurrence_tag
(
    recurrence_id BIGINT NOT NULL REFERENCES recurrence (id) ON DELETE CASCADE,
    tag_id        BIGINT NOT NULL REFERENCES tag (id) ON DELETE CASCADE,
    PRIMARY KEY (recurrence_id, tag_id)
);

CREATE INDEX recurrence_tag_tag_idx ON recurrence_tag (tag_id);
