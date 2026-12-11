# Migrar o banco para o Neon (grátis e sem expirar)

O PostgreSQL grátis do Render **é apagado cerca de 30 dias depois de criado**. Se o seu banco é do Render,
siga estes passos para levar tudo para o [Neon](https://neon.tech) (plano grátis, sem prazo).
Leva uns 15 minutos e ninguém perde dados.

## 1. Descobrir onde está o banco hoje

No Render, abra o serviço da API → **Environment** e veja `DB_URL`.

- Se o endereço tem `render.com` (ex.: `dpg-xxxx.oregon-postgres.render.com`): é do Render → **migre**.
- Se tem `neon.tech`, `supabase.co` etc.: já está num serviço que não expira. Pode parar aqui.

## 2. Criar o banco no Neon

1. Crie a conta em neon.tech e um projeto (região **AWS São Paulo** ou **US East**).
2. Em **Connection Details**, copie a "connection string". Ela é assim:
   `postgresql://usuario:senha@ep-xxxx.sa-east-1.aws.neon.tech/neondb?sslmode=require`

## 3. Copiar os dados (pelo GitHub, sem instalar nada)

1. Pegue a URL do banco antigo no Render: banco → **Connections** → **External Database URL**.
2. No GitHub do projeto: **Settings → Secrets and variables → Actions → New repository secret**:
   - `OLD_DATABASE_URL` = URL externa do Render
   - `NEW_DATABASE_URL` = connection string do Neon
3. Em **Actions → Migrar banco → Run workflow**, digite `MIGRAR` e rode.
   O passo "Conferir contagens" mostra usuários, metas e registros nos dois bancos: devem bater.

> Faça isso num horário em que ninguém esteja registrando estudo (o que for registrado durante a cópia fica só no banco antigo).

## 4. Apontar a API para o banco novo

No Render, serviço da API → **Environment**, troque as três variáveis
(os valores saem da connection string do Neon):

| Variável      | Valor                                                                 |
|---------------|-----------------------------------------------------------------------|
| `DB_URL`      | `jdbc:postgresql://ep-xxxx.sa-east-1.aws.neon.tech/neondb?sslmode=require` |
| `DB_USER`     | o usuário da connection string                                        |
| `DB_PASSWORD` | a senha da connection string                                          |

Salve: o Render reinicia a API. Entre no site e confira se suas metas estão lá.

## 5. Depois

- Atualize o secret `DATABASE_URL` do backup diário para a URL do Neon (formato `postgresql://...`).
- Apague `OLD_DATABASE_URL` e `NEW_DATABASE_URL` do GitHub.
- Quando tiver certeza de que está tudo certo, apague o banco antigo no Render.
