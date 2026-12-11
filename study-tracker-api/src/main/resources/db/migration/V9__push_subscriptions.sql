-- Notificacoes push (chegam com o site fechado): um registro por navegador/aparelho que aceitou
CREATE TABLE push_subscriptions (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    endpoint   VARCHAR(1000) NOT NULL UNIQUE,
    p256dh     VARCHAR(200)  NOT NULL,
    auth       VARCHAR(100)  NOT NULL,
    created_at TIMESTAMP     NOT NULL
);

CREATE INDEX idx_push_subscriptions_user ON push_subscriptions (user_id);

-- Par de chaves VAPID do servidor (gerado sozinho no primeiro uso; linha unica)
CREATE TABLE push_keys (
    id          INTEGER PRIMARY KEY CHECK (id = 1),
    public_key  VARCHAR(200) NOT NULL,
    private_key VARCHAR(200) NOT NULL
);
