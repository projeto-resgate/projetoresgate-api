-- Usuários do sistema e os tokens de autenticação.
-- pg_trgm acelera as buscas por trecho de texto (LIKE '%termo%') usadas nas listagens.
CREATE EXTENSION IF NOT EXISTS pg_trgm;

CREATE TABLE users (
    id            UUID PRIMARY KEY,
    name          VARCHAR(255) NOT NULL,
    nickname      VARCHAR(255),
    email         VARCHAR(255) NOT NULL,
    password      VARCHAR(255),
    token_version BIGINT       NOT NULL DEFAULT 0,
    date_created  TIMESTAMP,
    date_updated  TIMESTAMP,
    deleted_at    TIMESTAMP
);

-- Únicos só entre os registros não excluídos: o soft delete mantém a linha, e um índice único comum
-- impediria recadastrar o mesmo valor depois da exclusão. O mesmo vale para os uq_* das outras tabelas.
CREATE UNIQUE INDEX uq_users_email ON users (email) WHERE deleted_at IS NULL;
CREATE INDEX idx_users_email ON users (email);
CREATE INDEX idx_users_name ON users (name);
CREATE INDEX idx_users_nickname ON users (nickname);
CREATE INDEX idx_users_name_trgm ON users USING GIN (name gin_trgm_ops);
CREATE INDEX idx_users_nickname_trgm ON users USING GIN (nickname gin_trgm_ops);

CREATE TABLE user_roles (
    user_id UUID         NOT NULL,
    role    VARCHAR(255) NOT NULL,
    CONSTRAINT fk_user_roles_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE TABLE refresh_tokens (
    id           UUID PRIMARY KEY,
    token_hash   VARCHAR(255) NOT NULL UNIQUE,
    user_id      UUID         NOT NULL,
    expiry_date  TIMESTAMP    NOT NULL,
    date_created TIMESTAMP    NOT NULL,
    CONSTRAINT fk_refresh_tokens_user FOREIGN KEY (user_id) REFERENCES users (id)
);

CREATE INDEX idx_refresh_tokens_user_id ON refresh_tokens (user_id);
CREATE INDEX idx_refresh_tokens_expiry_date ON refresh_tokens (expiry_date);

CREATE TABLE password_reset_tokens (
    id          UUID PRIMARY KEY,
    token_hash  VARCHAR(255) NOT NULL,
    user_id     UUID         NOT NULL,
    expiry_date TIMESTAMP    NOT NULL,
    CONSTRAINT fk_password_reset_tokens_user FOREIGN KEY (user_id) REFERENCES users (id)
);
