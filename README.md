# Study Tracker — Sistema de Gestão, Registro e Incentivo aos Estudos

[![CI](https://github.com/allantavaress/study-tracker/actions/workflows/ci.yml/badge.svg)](https://github.com/allantavaress/study-tracker/actions/workflows/ci.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Spring Boot 3](https://img.shields.io/badge/Spring%20Boot-3-6db33f)
![React + TypeScript](https://img.shields.io/badge/React-TypeScript-3178c6)
![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-336791)

Implementação da *Especificação Técnica e Arquitetura* (Java 21 + Spring Boot 3, React + TypeScript, PostgreSQL).

📄 **[Documentação do sistema em PDF](docs/Study-Tracker-Documentacao.pdf)**: visão geral, telas, arquitetura, modelo de dados, regras de negócio, API, segurança, testes e deploy.

![Dashboard com ofensiva, mapa de calor do ano e metas ativas](docs/screenshots/dashboard.png)

## Telas

<table>
  <tr>
    <td width="50%"><img src="docs/screenshots/pomodoro.png" alt="Cronômetro Pomodoro aberto sobre o dashboard"><br><sub><b>Pomodoro</b>: continua contando ao recarregar a página e registra a sessão com um clique.</sub></td>
    <td width="50%"><img src="docs/screenshots/dashboard-dark.png" alt="Dashboard no modo escuro"><br><sub><b>Modo escuro</b>, com a paleta em degradê do app.</sub></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/metas.png" alt="Página de metas com progresso por horas e por questões"><br><sub><b>Metas</b> por horas ou questões, com progresso calculado a partir das sessões.</sub></td>
    <td><img src="docs/screenshots/conquistas.png" alt="Página de conquistas com medalhas desbloqueadas"><br><sub><b>Conquistas</b> desbloqueadas automaticamente.</sub></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/historico.png" alt="Histórico de sessões com filtros e exportação"><br><sub><b>Histórico</b> com filtros e exportação em JSON/CSV.</sub></td>
    <td align="center"><img src="docs/screenshots/celular.png" alt="Dashboard no celular, modo escuro" width="260"><br><sub><b>Celular</b>: layout próprio e instalável como app (PWA).</sub></td>
  </tr>
</table>

## Estrutura

```
study-tracker-api/   Backend (Spring Boot, Maven, Flyway, Swagger)
study-tracker-web/   Frontend (Vite, React, TypeScript, Tailwind CSS, React Router, Axios) — instalável como app (PWA)
deploy/              Colocar no ar: Docker Compose com PostgreSQL, API, Caddy (HTTPS automático) e backup diário
.github/workflows/   CI: testes do backend e do frontend + teste do deploy a cada push
```

## Recursos

- Metas (horas, questões ou capítulos), registro de sessões, histórico com filtros, progresso automático.
- **Cronograma (opcional)** em dois modos: **dias fixos** (segunda Matemática, terça Português… com a semana mostrando o que foi feito e o que ficou para trás) ou **sequencial** (uma fila sem dia marcado: a matéria da vez só muda quando você registra um estudo dela, ou pula). O dashboard mostra o que estudar hoje.
- Ofensiva (dias seguidos), recorde, conquistas e **aviso de ofensiva em risco** (faixa no dashboard e lembrete à noite, a partir das 19h, se o app estiver aberto).
- **Mapa de calor** dos últimos 12 meses no dashboard (cor pela quantidade estudada no dia).
- **Cronômetro / Pomodoro** (25/5/15 min, pausa longa a cada 4, tempos ajustáveis): sobrevive a recarregar a página, mostra o tempo no título da aba, toca um som e notifica no fim de cada fase; "Concluir e registrar" abre o registro com a duração preenchida. No fim de cada foco do Pomodoro o registro já abre sozinho com o tempo daquele foco (dá para desligar nos ajustes do cronômetro).
- **Gráficos no Histórico**: horas por semana, % de acerto nas questões e tempo por matéria (4 semanas, 12 semanas ou 6 meses), cada um com "Ver tabela".
- **Revisão espaçada**: ao registrar, "Agendar revisões" cria lembretes para revisar o tópico em 1, 7 e 30 dias; o dashboard mostra as de hoje e o push avisa às 8h.
- **Simulados**: registro de cada prova (questões, acertos, tempo) com gráfico de evolução do aproveitamento; entram no backup.
- **Relatório para PDF** (Histórico → Relatório): resumo do período, tempo por matéria, simulados e todas as sessões, pronto para "Imprimir → Salvar como PDF".
- **Atalhos no computador**: `N` registra estudo, `T` abre o cronômetro, `1`–`7` trocam de página e `?` mostra a lista.
- **Minha conta**: trocar senha, baixar backup (JSON, com metas, sessões e cronograma) e **restaurar backup** (por exemplo, para migrar do modo local para o servidor).
- Modo escuro, layout para celular, instalação na tela inicial (PWA).

## Colocar no ar (servidor com Docker)

Pré-requisitos: um servidor Linux com Docker e um domínio com registro DNS tipo **A** apontando para o IP dele (portas 80 e 443 abertas).

```bash
git clone <seu-repositorio> study-tracker && cd study-tracker/deploy
cp .env.example .env
nano .env                       # DOMAIN, POSTGRES_PASSWORD e JWT_SECRET (openssl rand -base64 48)
docker compose up -d --build
```

1. Abra `https://SEU_DOMINIO` (o certificado HTTPS é emitido sozinho pelo Caddy no primeiro acesso) e crie sua conta em **Cadastre-se**.
2. Feche o cadastro: no `.env` mude `REGISTRATION_ENABLED=false` e rode `docker compose up -d`.
3. Se você já usava a versão local, baixe o backup em **Minha conta → Baixar backup** lá e restaure-o em **Minha conta → Restaurar backup** no servidor.

O que sobe: `db` (PostgreSQL 16, dados no volume `db-data`), `api` (Spring Boot, só acessível pela rede interna), `web` (Caddy: serve o frontend e repassa `/api/*` para a API; HSTS, CSP e demais cabeçalhos de segurança) e `backup`. Swagger e os endpoints do actuator (exceto `/actuator/health`) não ficam expostos na internet.

**Backups:** o serviço `backup` faz um `pg_dump` compactado ao subir e depois uma vez por dia em `deploy/backups/`, apagando os arquivos com mais de `BACKUP_KEEP_DAYS` dias (padrão 14). Copie essa pasta para fora do servidor de vez em quando. Para restaurar (apaga os dados atuais e pede para digitar `RESTAURAR`):
```bash
./restore.sh backups/study_tracker_2026-12-10_0300.sql.gz
```

**Atualizar** para uma nova versão: `git pull && docker compose up -d --build` (as migrations rodam sozinhas).

**Logs:** `docker compose logs -f api` (ou `web`, `db`, `backup`).

## Como rodar localmente

### 1. Banco de dados (PostgreSQL 16 via Docker)
```powershell
cd study-tracker-api
docker compose up -d
```

### 2. Backend (http://localhost:8080)
```powershell
cd study-tracker-api
mvn spring-boot:run
```
- Swagger UI: http://localhost:8080/swagger-ui.html
- As migrations `V1` (tabelas), `V2` (usuário do seed + 8 conquistas), `V3` (senha dos usuários), `V4` (acentos das conquistas) e `V5` (cronograma) rodam sozinhas ao subir.
- Configuração por variáveis de ambiente: `DB_URL`, `DB_USER`, `DB_PASSWORD`, `PORT`, `CORS_ORIGINS`, `STREAK_MIN_MINUTES` (padrão 15), `JWT_SECRET`, `JWT_EXPIRATION_HOURS` (padrão 168 = 7 dias), `REGISTRATION_ENABLED` (padrão `true`), `AUTH_MAX_FAILED_ATTEMPTS` (5), `AUTH_LOCKOUT_MINUTES` (15), `ADMIN_EMAILS` (e-mails, separados por vírgula, de quem gerencia o ranking; vazio = ninguém).
- Opcionais: `RESEND_API_KEY` + `MAIL_FROM` (ex.: `Study Tracker <nao-responda@seudominio.com>`) + `FRONTEND_URL` (endereço do site, para o link do e-mail) ligam o **"Esqueci minha senha"** por e-mail via [Resend](https://resend.com); sem eles o link não aparece no login. `SENTRY_DSN` liga os avisos de erro da API no [Sentry](https://sentry.io) (no site, `VITE_SENTRY_DSN` na Vercel).
- Testes: `mvn test` (unitários + testes ponta a ponta com as migrations reais em H2 modo PostgreSQL, incluindo cadastro, login, troca de senha, backup/restauração, mapa de calor, ranking e isolamento de dados entre usuários). Um dos testes sobe um **PostgreSQL 16 de verdade embutido** (sem Docker) e roda as migrations nele.

## Contas e login

Cada pessoa cria a própria conta em `/cadastro` e só enxerga as próprias metas, sessões e conquistas. A sessão dura 7 dias (depois pede login de novo).

Com o deploy da pasta `deploy/` o HTTPS, o segredo do JWT e o mesmo endereço para frontend e API já ficam resolvidos (veja "Colocar no ar"). Sem `JWT_SECRET` o backend usa um segredo de desenvolvimento conhecido e avisa no log; com `REGISTRATION_ENABLED=false` a tela de cadastro passa a dizer que está fechado, mas quem já tem conta continua entrando.

**Admin do ranking:** quem tem o e-mail em `ADMIN_EMAILS` vê o botão "Gerenciar" no Ranking. Lá define o título do 1º e do último colocado (ao vivo, no período que cada um está vendo; só aparecem quando há disputa: 2+ pessoas, o líder já estudou e nem todos estão empatados), a meta semanal do grupo, quem participa do placar (tirar alguém não afeta a conta dele) e gera uma senha provisória para quem esqueceu a sua (a pessoa entra com ela e o app pede para trocá-la).

**Ranking:** setas de subiu/desceu em relação a ontem, barra da meta do grupo e hall da fama (semanas fechadas: quem terminou em 1º e em último, quantas vezes e sequência de 1º lugar). Quando alguém ultrapassa você na semana, ou o grupo bate a meta, chega um aviso no app.

**Desafios, reações e perfil:** o admin cria desafios da semana (ex.: "100 questões", "10h de estudo"); quem cumpre ganha um selo 🏅 no ranking e um aviso. Dá para reagir ao desempenho dos outros (🔥👏😂💪, uma de cada por dia, tocando de novo tira). O nome de cada pessoa abre o perfil dela: ofensiva, horas, vezes em 1º/último e conquistas (nunca o que foi estudado). Domingo às 20h chega o **resumo da semana** por push (horas, comparação com a semana anterior e posição).

**Notificações push:** em Minha conta, "Ativar notificações neste aparelho". Chegam com o site fechado: ultrapassagens, meta do grupo, matéria do dia no cronograma (8h) e ofensiva em risco (20h). As chaves VAPID são geradas sozinhas e guardadas no banco (`VAPID_PUBLIC_KEY`/`VAPID_PRIVATE_KEY` fixam outras; `PUSH_ENABLED=false` desliga). No iPhone, só com o app instalado na tela de início.

Segurança: senhas com hash BCrypt; token JWT assinado (HS256) enviado no header `Authorization`; mesma mensagem para e-mail inexistente e senha errada; bloqueio de 15 min após 5 tentativas erradas (em memória; zera se a API reiniciar). Atrás do proxy o bloqueio vale por e-mail, pois a API não confia no cabeçalho `X-Forwarded-For` (que poderia ser forjado para driblar o bloqueio). A troca de senha exige a senha atual e conta tentativas erradas do mesmo jeito. O token fica no `localStorage` do navegador; a CSP do Caddy proíbe scripts de outras origens e scripts inline, o que reduz o risco de ele ser roubado por XSS.

**Conta de demonstração** (só no modo demo em memória, criada pelo script de seed): `demo@studytracker.local` / `demo-study-2026`.

### 3. Frontend (http://localhost:5173)
```powershell
cd study-tracker-web
npm install
npm run dev
```
A URL da API vem de `VITE_API_URL` (padrão `http://localhost:8080/api`; no Docker é `/api`, no mesmo domínio).

- Testes: `npm test` (lógica do cronômetro/Pomodoro, mapa de calor, formatação e telas de login/cadastro, com Vitest e Testing Library).
- O service worker (PWA) só é registrado no build de produção (`npm run build`), para não atrapalhar o desenvolvimento.

### CI (GitHub Actions)
A cada push e pull request, `.github/workflows/ci.yml` roda: os testes do backend (`mvn verify`), os testes e o build do frontend, e um **teste do deploy** que sobe o `docker compose` completo com `DOMAIN=localhost` e confere a página, a API, o health check e que o Swagger não está exposto.

## Endpoints

Públicas: `GET /api/auth/config`, `POST /api/auth/register`, `POST /api/auth/login`, `POST /api/auth/forgot-password`, `POST /api/auth/reset-password` (devolvem `token`) e `GET /actuator/health`. Todas as outras exigem `Authorization: Bearer <token>` e respondem 401 sem ele.

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/auth/me` | Usuário logado |
| PUT | `/api/auth/password` | Trocar senha (`currentPassword`, `newPassword`) |
| GET | `/api/dashboard` | Tudo do dashboard em uma chamada |
| GET/POST | `/api/goals` | Listar (`?status=`) / criar meta |
| GET/PUT/DELETE | `/api/goals/{id}` | Detalhe / editar título, prazo, alvo / excluir (com registros) |
| PATCH | `/api/goals/{id}/status` | Concluir, pausar, retomar |
| GET/POST | `/api/study-logs` | Listar paginado (`goalId`, `category`, `startDate`, `endDate`, `page`, `size`) / registrar estudo |
| PUT/DELETE | `/api/study-logs/{id}` | Editar / excluir registro (recalcula meta e ofensiva) |
| GET | `/api/achievements` | Catálogo de conquistas (com `unlocked`) |
| GET | `/api/export` | `format=json`, ou `format=csv&type=logs\|goals` |
| POST | `/api/import` | Restaura um backup JSON do export (`?replace=true` para substituir os dados atuais; sem isso responde 409 se já houver metas) |
| GET | `/api/stats/heatmap` | Minutos estudados por dia (`?days=`, padrão 365, máx. 731) com nível de 0 a 4 |
| GET | `/api/ranking` | Ranking entre os usuários (`?period=WEEK\|MONTH\|ALL`, padrão WEEK): só nome, minutos, ofensiva e posição |
| GET/POST | `/api/ranking/reactions` | Reações da semana / dar ou tirar (`toUserId`, `emoji`) |
| GET | `/api/ranking/users/{id}/profile` | Perfil de um participante |
| GET | `/api/challenges` | Desafios da semana com o progresso de cada um (admin: `/api/admin/challenges`) |
| GET | `/api/reviews` | Revisões de hoje/atrasadas e próximas; `POST /api/reviews/from-log/{id}` agenda, `POST /api/reviews/{id}/done` conclui |
| GET/POST/PUT/DELETE | `/api/mock-exams` | Simulados |
| GET | `/api/stats/overview` | Gráficos: por semana (`?weeks=`, 1 a 52), por matéria e totais |

O `GET /api/dashboard` também devolve `streakAtRisk` (há ofensiva, mas ainda não se estudou hoje) e `minStreakMinutes`.

## Banco de dados

O PostgreSQL grátis do Render expira. Para levar os dados para o Neon (grátis, sem prazo), siga [docs/MIGRAR_BANCO.md](docs/MIGRAR_BANCO.md): a cópia roda pelo GitHub Actions ("Migrar banco").

## Limitações conhecidas

- No iPhone, notificações só funcionam com o app instalado na tela inicial (iOS 16.4+).
- O bloqueio de tentativas de login fica em memória: reiniciar a API zera a contagem.
- Os arquivos de Docker/Caddy não puderam ser executados na máquina onde foram escritos (sem Docker); quem os valida é o teste de deploy do CI.

## Decisões de implementação

- **Ofensiva calculada a partir dos registros**, não por contador incremental. Um dia conta se o total estudado nele for ≥ `STREAK_MIN_MINUTES`. Assim registros retroativos, edições e exclusões nunca desincronizam a ofensiva (mesma filosofia da regra 3 da spec). A ofensiva continua viva até o fim do dia seguinte ao último estudo. O recorde (`longest_streak`) nunca diminui.
- **Progresso sempre via `SUM`** no banco (`ProgressCalculator`); a meta vira `CONCLUIDA` ao atingir 100% e volta a `EM_ANDAMENTO` se a exclusão/edição de um registro (ou aumento do alvo) a deixar abaixo disso.
- **Regras de negócio só no backend** (RNF01): o frontend apenas formata e exibe o que a API devolve.
- "Hoje" usa o fuso `America/Sao_Paulo` (`app.zone`).
- Autenticação com Spring Security + JWT (RNF05): o `CurrentUserProvider` lê o id do usuário do token, e todos os serviços filtram por ele.

### Além do que a spec lista (necessário para cobrir os RFs)
- `PUT /api/study-logs/{id}` (RF03 fala em registro "editado").
- `PATCH /api/goals/{id}/status` (RF01 pede "concluir").
- `GET /api/achievements` e `GET /api/export` (RF06/RF08 citam, mas não detalham o contrato).

### Divergência na spec
A stack pede **TypeScript**, mas a árvore de pastas lista `.jsx`/`.js` e o comando `--template react`. Foi usado TypeScript (`.tsx`/`.ts`).
