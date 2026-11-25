-- Audit log (BE-17): chi ha creato, modificato o eliminato cosa in una board; data = istantanea dell'elemento
-- (dopo la modifica, o prima dell'eliminazione).
CREATE TABLE audit_log
(
    id          BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    board_id    BIGINT      NOT NULL REFERENCES board (id) ON DELETE CASCADE,
    user_id     BIGINT      NOT NULL REFERENCES app_user (id),
    created_at  TIMESTAMPTZ NOT NULL DEFAULT clock_timestamp(),
    entity_type VARCHAR(20) NOT NULL,
    entity_id   BIGINT      NOT NULL,
    action      VARCHAR(10) NOT NULL CHECK (action IN ('CREATE', 'UPDATE', 'DELETE')),
    data        JSONB       NOT NULL
);

CREATE INDEX audit_log_board_idx ON audit_log (board_id, id DESC);
CREATE INDEX audit_log_entity_idx ON audit_log (board_id, entity_type, entity_id);
