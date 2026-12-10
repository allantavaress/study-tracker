-- Usuario padrao (primeiro id da sequence = 1). Login via JWT fica para evolucao futura (RNF05).
INSERT INTO users (name, email) VALUES ('Estudante', 'estudante@studytracker.local');

INSERT INTO user_stats (user_id) SELECT id FROM users WHERE email = 'estudante@studytracker.local';

INSERT INTO achievements (code, title, description, icon) VALUES
    ('FIRST_STEP',      'Primeiro Passo',       'Registrou a primeira sessao de estudo',  'footprints'),
    ('STREAK_5',        'Ritmo Constante',      'Estudou por 5 dias seguidos',            'flame'),
    ('STREAK_7',        '7 Dias Seguidos',      'Estudou por 7 dias seguidos',            'calendar'),
    ('STREAK_30',       'Habito de Ferro',      'Estudou por 30 dias seguidos',           'shield'),
    ('FOCUS_10H',       '10 Horas Focadas',     'Acumulou 10 horas de estudo',            'timer'),
    ('FOCUS_100H',      '100 Horas Focadas',    'Acumulou 100 horas de estudo',           'mountain'),
    ('QUESTIONS_100',   'Centena de Questoes',  'Resolveu 100 questoes',                  'pencil'),
    ('FIRST_GOAL_DONE', 'Primeira Meta Batida', 'Concluiu a primeira meta de estudo',     'trophy');
