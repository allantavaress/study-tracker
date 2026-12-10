-- Autenticacao (RNF05): hash BCrypt da senha. Nulo para o usuario padrao do seed (V2), que nao faz login.
ALTER TABLE users ADD COLUMN password_hash VARCHAR(100);
