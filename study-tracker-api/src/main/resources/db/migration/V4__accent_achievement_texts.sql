-- Acentuacao dos textos das conquistas criados na V2 (os codigos nao mudam).
UPDATE achievements SET description = 'Registrou a primeira sessão de estudo' WHERE code = 'FIRST_STEP';
UPDATE achievements SET title = 'Hábito de Ferro' WHERE code = 'STREAK_30';
UPDATE achievements SET title = 'Centena de Questões', description = 'Resolveu 100 questões' WHERE code = 'QUESTIONS_100';
