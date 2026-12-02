-- BE-20: account chiusi (da una data) e categorie archiviate: non si usano in operazioni nuove ma restano nello
-- storico, nei filtri e nelle statistiche.
ALTER TABLE account ADD COLUMN closed_at DATE;
ALTER TABLE category ADD COLUMN archived BOOLEAN NOT NULL DEFAULT FALSE;
