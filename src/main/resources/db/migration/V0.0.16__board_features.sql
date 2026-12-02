-- BE-24: funzionalita' opzionali per board. Le board esistenti le hanno tutte abilitate.
ALTER TABLE board ADD COLUMN goals_enabled BOOLEAN NOT NULL DEFAULT TRUE;
