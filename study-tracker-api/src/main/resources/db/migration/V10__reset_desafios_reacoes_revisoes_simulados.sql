-- Recuperar senha por e-mail: guarda so o hash do token (o link do e-mail leva o token em si)
CREATE TABLE password_reset_tokens (
    id          BIGSERIAL PRIMARY KEY,
    user_id     BIGINT      NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    token_hash  VARCHAR(64) NOT NULL UNIQUE,
    expires_at  TIMESTAMP   NOT NULL,
    used_at     TIMESTAMP,
    created_at  TIMESTAMP   NOT NULL
);
CREATE INDEX idx_password_reset_tokens_user ON password_reset_tokens (user_id);

-- Desafios da semana (criados pelo admin): ex. "100 questoes" ou "10h"
CREATE TABLE challenges (
    id          BIGSERIAL PRIMARY KEY,
    title       VARCHAR(120) NOT NULL,
    metric      VARCHAR(20)  NOT NULL,
    target      INTEGER      NOT NULL CHECK (target > 0),
    week_start  DATE         NOT NULL,
    created_at  TIMESTAMP    NOT NULL
);
CREATE INDEX idx_challenges_week ON challenges (week_start);

-- Reacoes no ranking: cada pessoa da no maximo uma de cada emoji por dia para outra
CREATE TABLE reactions (
    id             BIGSERIAL PRIMARY KEY,
    from_user_id   BIGINT     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    to_user_id     BIGINT     NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    emoji          VARCHAR(16) NOT NULL,
    reaction_date  DATE       NOT NULL,
    created_at     TIMESTAMP  NOT NULL,
    CONSTRAINT uq_reaction UNIQUE (from_user_id, to_user_id, emoji, reaction_date)
);
CREATE INDEX idx_reactions_to_date ON reactions (to_user_id, reaction_date);

-- Revisao espacada: 1, 7 e 30 dias depois de um estudo
CREATE TABLE reviews (
    id            BIGSERIAL PRIMARY KEY,
    user_id       BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    study_log_id  BIGINT       NOT NULL REFERENCES study_logs (id) ON DELETE CASCADE,
    topic         VARCHAR(150) NOT NULL,
    interval_days INTEGER      NOT NULL,
    due_date      DATE         NOT NULL,
    done_at       TIMESTAMP,
    CONSTRAINT uq_review UNIQUE (study_log_id, interval_days)
);
CREATE INDEX idx_reviews_user_due ON reviews (user_id, due_date);

-- Simulados: nota e tempo de prova
CREATE TABLE mock_exams (
    id                BIGSERIAL PRIMARY KEY,
    user_id           BIGINT       NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    title             VARCHAR(120) NOT NULL,
    exam_date         DATE         NOT NULL,
    total_questions   INTEGER      NOT NULL CHECK (total_questions > 0),
    correct_answers   INTEGER      NOT NULL CHECK (correct_answers >= 0),
    duration_minutes  INTEGER,
    notes             TEXT,
    created_at        TIMESTAMP    NOT NULL,
    CONSTRAINT ck_mock_exam_score CHECK (correct_answers <= total_questions)
);
CREATE INDEX idx_mock_exams_user_date ON mock_exams (user_id, exam_date);
