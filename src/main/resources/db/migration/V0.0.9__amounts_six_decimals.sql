-- Importi con 6 decimali: utili per una futura integrazione della parte finanziaria (quote, prezzi unitari).
ALTER TABLE account ALTER COLUMN initial_balance TYPE NUMERIC(19, 6);
ALTER TABLE entry ALTER COLUMN amount TYPE NUMERIC(19, 6);
