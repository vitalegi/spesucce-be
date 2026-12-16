-- Nome visualizzato scelto dall'utente; NULL = si usa lo username di Cognito.
ALTER TABLE app_user ADD COLUMN display_name VARCHAR(100);
