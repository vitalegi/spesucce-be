-- Obiettivi di spesa (BE-13): ripartizione percentuale delle uscite tra gli account della board.
-- category_id NULL = obiettivo globale; valid_from/valid_to entrambi NULL = obiettivo di default (vale sempre).
CREATE TABLE goal
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id    BIGINT NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    category_id BIGINT REFERENCES category (id) ON DELETE CASCADE,
    valid_from  DATE,
    valid_to    DATE,
    CHECK ((valid_from IS NULL) = (valid_to IS NULL)),
    CHECK (valid_from <= valid_to)
);

CREATE INDEX goal_board_idx ON goal (board_id);
-- al massimo un default per ambito (globale o singola categoria); le sovrapposizioni degli intervalli le
-- controlla il service
CREATE UNIQUE INDEX goal_default_uq ON goal (board_id, COALESCE(category_id, 0)) WHERE valid_from IS NULL;

CREATE TABLE goal_share
(
    goal_id    BIGINT        NOT NULL REFERENCES goal (id) ON DELETE CASCADE,
    account_id BIGINT        NOT NULL REFERENCES account (id) ON DELETE CASCADE,
    percentage NUMERIC(9, 6) NOT NULL CHECK (percentage >= 0 AND percentage <= 100),
    PRIMARY KEY (goal_id, account_id)
);

CREATE INDEX goal_share_account_idx ON goal_share (account_id);
