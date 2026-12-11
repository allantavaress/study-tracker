-- Cronograma de estudos (opcional, no maximo um por usuario).
-- SEMANAL: cada materia tem um dia da semana fixo. SEQUENCIAL: as materias seguem uma fila, sem dia fixo;
-- current_position aponta a proxima e avanca quando o usuario estuda (ou pula) a materia da vez.
CREATE TABLE study_schedules (
    user_id BIGINT PRIMARY KEY REFERENCES users(id) ON DELETE CASCADE,
    mode VARCHAR(20) NOT NULL CHECK (mode IN ('SEMANAL', 'SEQUENCIAL')),
    current_position INTEGER NOT NULL DEFAULT 0 CHECK (current_position >= 0),
    completed_cycles INTEGER NOT NULL DEFAULT 0 CHECK (completed_cycles >= 0),
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE study_schedule_items (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES study_schedules(user_id) ON DELETE CASCADE,
    sort_order INTEGER NOT NULL CHECK (sort_order >= 0),
    subject VARCHAR(80) NOT NULL,
    -- Meta opcional: se a meta for excluida, o item continua no cronograma (casando pelo nome).
    goal_id BIGINT REFERENCES goals(id) ON DELETE SET NULL,
    -- 1 = segunda ... 7 = domingo (ISO). Obrigatorio no modo SEMANAL, nulo no SEQUENCIAL.
    day_of_week INTEGER CHECK (day_of_week BETWEEN 1 AND 7)
);

CREATE INDEX idx_study_schedule_items_user_id ON study_schedule_items(user_id);
