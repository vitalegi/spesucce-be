CREATE TABLE app_user
(
    id           BIGINT GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    sub          VARCHAR(255) NOT NULL UNIQUE,
    username     VARCHAR(255),
    created_at   TIMESTAMPTZ  NOT NULL DEFAULT now()
);
