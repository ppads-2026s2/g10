# Guia de passagem — como o grupo assume o projeto

Até a Sprint 3, o site publicado, o banco e os serviços de e-mail e login estavam nas contas pessoais do Henrique Storai. Este guia mostra como o grupo monta **a própria estrutura** a partir do código deste repositório.

O código está todo aqui, na branch `SPRINT3` (e na `main`). Nada precisa ser copiado à mão: o banco é criado sozinho pelo próprio sistema.

| O quê | Era do Henrique | O grupo precisa |
|---|---|---|
| Código | — | Já está neste repositório |
| Banco (PostgreSQL) | Supabase pessoal | Criar um projeto Supabase próprio (passo 2) |
| Hospedagem | Render pessoal + repositório de deploy pessoal | Criar um serviço Render próprio (passo 3) |
| E-mails | Brevo pessoal | Opcional: conta Brevo própria (passo 4) |
| Login Microsoft | App no Entra ID pessoal | Opcional: app próprio (passo 5) |

> O site do Henrique (`auditorio-inteligente.onrender.com`) foi a URL entregue na Sprint 3. Ele continua no ar até a avaliação, mas não é do grupo. O site novo terá outro endereço.

---

## 1. Rodar no computador

Precisa de:

- **Java 17** (JDK), **Maven 3.9+** e **Git**
- **Docker Desktop**, só para os testes de integração (`mvn verify`)

```powershell
git clone -b SPRINT3 https://github.com/ppads-2026s2/g10.git
cd g10\backend
mvn test
```

O `mvn test` roda os testes de unidade e não precisa de banco. Com o Docker Desktop aberto, o `mvn verify` roda também os testes com PostgreSQL de verdade. O Testcontainers cria um banco temporário e o apaga no final.

> O Docker Desktop atual traz o Docker 29, que exige **Testcontainers 1.21.4 ou mais novo**. O `pom.xml` já está nessa versão. Se alguém voltar para uma versão anterior, os testes falham com *"Could not find a valid Docker environment"*.

Para subir o sistema localmente, é preciso o banco do passo 2. Veja o item 6 do `docs/configuracao-sprint3.md`.

---

## 2. Banco de dados — Supabase

1. Crie uma conta em https://supabase.com e um **New project**. Anote a senha do banco que você definir.
2. No projeto, clique em **Connect** e escolha **Session pooler**. Ali aparecem host, porta, usuário e banco.
3. Monte as três variáveis:

   | Variável | Valor |
   |---|---|
   | `DB_URL` | `jdbc:postgresql://<host do Session pooler>:5432/postgres?sslmode=require` |
   | `DB_USERNAME` | o usuário do Session pooler (formato `postgres.<id-do-projeto>`) |
   | `DB_PASSWORD` | a senha do banco do passo 1 |

**Use o Session pooler, e não a conexão direta (Direct connection).** A conexão direta usa IPv6, e o Render não alcança esse endereço.

**Não é preciso rodar nenhum SQL.** Na primeira vez que o sistema sobe, o **Flyway** aplica sozinho as migrações em `backend/src/main/resources/db/migration/`:

| Migração | Cria |
|---|---|
| `V1__schema_inicial.sql` | Campus, prédio, espaço, evento, sessão (e a regra de conflito de horário no banco) |
| `V2__corrige_exclude_espaco_online.sql` | Ajuste da regra de conflito para espaços online |
| `V3__usuarios_e_inscricoes.sql` | Usuários, inscrições, notificações e as **contas de organizador** |

No log do sistema aparece `Successfully applied 3 migrations`. Nunca edite uma migração que já rodou: para mudar o banco, crie uma `V4__...sql` nova.

O Supabase grátis **pausa o projeto depois de 1 semana sem uso**. Para voltar, entre no painel e clique em **Restore**.

---

## 3. Hospedagem — Render

### 3.1 O repositório

O Render não consegue ler este repositório, porque ele é da organização da disciplina e o app do Render não está autorizado nela. Há dois caminhos:

- **A)** Pedir ao professor para autorizar o app do Render na organização `ppads-2026s2`. Aí o Render lê o `g10` direto.
- **B)** Fazer como na Sprint 2: criar um **repositório pessoal privado** (ex.: `auditorio-deploy`) só para o Render, e enviar o código para ele:

  ```powershell
  cd C:\Dev\g10
  git remote add deploy https://github.com/<seu-usuario>/auditorio-deploy.git
  git push deploy refs/heads/SPRINT3:refs/heads/main
  ```

  A cada atualização, repita o último comando. O Render publica sozinho.

### 3.2 O serviço

No Render, clique em **New → Web Service**, escolha o repositório e preencha:

| Campo | Valor |
|---|---|
| **Language / Runtime** | Docker |
| **Branch** | `main` (no caminho B) ou a branch que vocês usarem |
| **Root Directory** | `backend` |
| **Dockerfile Path** | `./Dockerfile` |
| **Instance Type** | Free |

O `backend/Dockerfile` compila com Maven e roda o `.jar`. A porta é lida da variável `PORT`, que o próprio Render define.

### 3.3 Variáveis de ambiente (aba Environment)

| Variável | Valor | Obrigatória? |
|---|---|---|
| `DB_URL`, `DB_USERNAME`, `DB_PASSWORD` | Do passo 2 | Sim |
| `JWT_SECRET` | Um valor aleatório **novo** (comando abaixo) | **Sim** |
| `APP_URL` | O endereço do site de vocês, ex.: `https://<nome>.onrender.com` | Sim |
| `BREVO_API_KEY`, `EMAIL_REMETENTE` | Do passo 4 | Não |
| `MICROSOFT_CLIENT_ID`, `MICROSOFT_CLIENT_SECRET` | Do passo 5 | Não |

Para gerar o `JWT_SECRET`, rode no PowerShell:

```powershell
[Convert]::ToBase64String((1..48 | ForEach-Object { Get-Random -Maximum 256 }) -as [byte[]])
```

**Configure o `JWT_SECRET` antes do primeiro deploy.** Sem ele, o sistema usa o segredo de desenvolvimento, que está escrito no repositório. Com esse segredo, qualquer pessoa consegue fabricar um login de organizador.

O plano grátis **desliga o site depois de 15 minutos sem acesso**. O primeiro acesso depois disso demora uns 50 segundos. Abra o site um pouco antes de apresentar.

---

## 4. E-mails — Brevo (opcional)

Sem o Brevo, o sistema funciona normalmente: as notificações aparecem no sininho, e o e-mail só é registrado no log. Para enviar de verdade, siga o item 3 do `docs/configuracao-sprint3.md`, com uma conta Brevo de vocês, e configure `BREVO_API_KEY` e `EMAIL_REMETENTE` no Render.

---

## 5. Login com a Microsoft (opcional)

Sem essa configuração, o botão "Entrar com Microsoft" simplesmente não aparece. Para ativar, siga o item 4 do `docs/configuracao-sprint3.md`, registrando um app de vocês. A **Redirect URI** tem de ser o endereço do site **de vocês**:

```
https://<nome-do-site-de-vocês>.onrender.com/login/oauth2/code/microsoft
```

O app do Henrique só aceita o endereço dele, então não serve para o site do grupo.

---

## 6. Contas de organizador

A `V3` cria estas contas de **organizador** em todo banco novo, todas com a senha inicial `Organizador@2026`:

`henrique.storai@auditorio.local`, `pedro.kihara@auditorio.local`, `gabriel.athia@auditorio.local`, `andre.contarelli@auditorio.local`, `gabriel.gabriel@auditorio.local`

Essa senha está escrita no repositório, então, no site novo:

1. Cada um entra com a própria conta e clica em **Trocar senha**.
2. A conta do Henrique pode ser desativada no **SQL Editor** do Supabase de vocês:

   ```sql
   update usuario
      set senha_hash = '$2a$10$' || substr(md5(random()::text) || md5(random()::text), 1, 53)
    where email = 'henrique.storai@auditorio.local';
   ```

   O valor gerado não corresponde a nenhuma senha, então a conta deixa de entrar.

Outros usuários (alunos) criam a conta na própria tela de login. Para promover alguém a **Organizador** ou **Assistente**, use a aba **Usuários**.

---

## 7. Onde está cada coisa

| Arquivo | O que tem |
|---|---|
| `README.md` | Visão geral, como rodar e lista de documentos |
| `docs/arquitetura.md` | Camadas, segurança, regras de inscrição e onde cada uma é garantida |
| `docs/configuracao-sprint3.md` | Variáveis de ambiente, Brevo e Microsoft, passo a passo |
| `docs/modelo-dominio.md` / `docs/diagrama-de-classes.md` | Modelo de domínio e diagrama de classes |
| `docs/plano-de-testes-sprint3.md` | Roteiro de testes manuais |
| `docs/roteiro-video-sprint3.md` | Roteiro do vídeo de demonstração |
| `backend/src/main/resources/static/demo-concorrencia.html` | Página que dispara inscrições simultâneas (aberta no site em `/demo-concorrencia.html`) |
| `backend/src/test/java/.../InscricaoConcorrenciaIT.java` | Testes de concorrência, fila e sessões no mesmo horário com Postgres real |

---

## 8. Checklist

- [ ] Projeto Supabase criado, com as variáveis do **Session pooler**
- [ ] Serviço Render criado (Docker, Root Directory `backend`)
- [ ] `JWT_SECRET` e `APP_URL` configurados **antes** do primeiro deploy
- [ ] Site no ar (**Live**) e login de organizador funcionando
- [ ] Senhas `Organizador@2026` trocadas; conta do Henrique desativada
- [ ] (Opcional) Brevo e login Microsoft com contas do grupo
- [ ] `mvn test` e `mvn verify` passando no computador de quem for mexer no código
