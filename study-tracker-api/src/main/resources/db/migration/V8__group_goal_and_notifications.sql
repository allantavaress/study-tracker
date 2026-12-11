-- Meta semanal do grupo (minutos somados de todos os participantes); nulo = sem meta
ALTER TABLE ranking_settings ADD COLUMN group_weekly_goal_minutes INTEGER;

-- Avisos para o usuario (ex.: "Jonas te ultrapassou no ranking da semana")
CREATE TABLE notifications (
    id         BIGSERIAL PRIMARY KEY,
    user_id    BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    message    VARCHAR(255) NOT NULL,
    created_at TIMESTAMP    NOT NULL,
    read_at    TIMESTAMP
);

CREATE INDEX idx_notifications_user_unread ON notifications (user_id, read_at);
