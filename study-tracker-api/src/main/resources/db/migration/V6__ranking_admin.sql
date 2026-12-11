-- Quem aparece no ranking (o admin escolhe; a conta continua funcionando normalmente fora dele)
ALTER TABLE users ADD COLUMN in_ranking BOOLEAN NOT NULL DEFAULT TRUE;

-- Configuracao unica do ranking: titulos do 1o e do ultimo colocado (nulo = sem titulo)
CREATE TABLE ranking_settings (
    id          INTEGER PRIMARY KEY CHECK (id = 1),
    first_title VARCHAR(40),
    last_title  VARCHAR(40)
);

INSERT INTO ranking_settings (id) VALUES (1);
