-- Trasferimenti ricorrenti: stessa logica delle ricorrenze delle entry (occorrenze calcolate al volo), in una tabella
-- separata cosi' statistiche di spesa e cashflow, che leggono solo "recurrence", non li vedono mai.
CREATE TABLE transfer_recurrence
(
    id              BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id        BIGINT         NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    frequency       VARCHAR(10)    NOT NULL CHECK (frequency IN ('WEEKLY', 'MONTHLY')),
    start_date      DATE           NOT NULL,
    end_date        DATE CHECK (end_date >= start_date),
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

CREATE INDEX transfer_recurrence_board_idx ON transfer_recurrence (board_id);
CREATE INDEX transfer_recurrence_from_account_idx ON transfer_recurrence (from_account_id);
CREATE INDEX transfer_recurrence_to_account_idx ON transfer_recurrence (to_account_id);
