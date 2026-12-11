-- Senha provisoria gerada pelo admin: a pessoa e lembrada de troca-la ate trocar
ALTER TABLE users ADD COLUMN must_change_password BOOLEAN NOT NULL DEFAULT FALSE;
