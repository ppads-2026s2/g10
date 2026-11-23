# Auditório Inteligente — Documento de implantação

Versão: **Sprint 4 — Versão final** (tag `SPRINT4`)
Sistema no ar: https://astonishing-compassion-production-d800e6f5.up.railway.app

Este documento explica como colocar o sistema no ar do zero, como configurá-lo, como atualizá-lo e
como resolver os problemas mais comuns. Para o uso das telas, veja o [Documento de uso](USO.md).

---

## 1. Visão geral

O sistema tem três partes, cada uma num serviço separado da Railway:

| Serviço | O que é | Pasta no repositório | Tecnologia |
|---|---|---|---|
| **Backend** | API REST com as regras de negócio | raiz (`pom.xml`, `src/`, `Dockerfile`) | Java 21, Spring Boot 3.3, Maven |
| **Front-end** | Telas usadas no navegador | `frontend/` | HTML, CSS e JavaScript puros, servidos por nginx |
| **Banco de dados** | Dados do sistema, inclusive os arquivos de materiais | — (serviço da Railway) | PostgreSQL |

```
Navegador ──HTTPS──► Front-end (nginx)
                        │  /          → telas (index.html, verificar.html)
                        │  /api/...   → repassado para o backend
                        ▼
                     Backend (Spring Boot) ──► PostgreSQL
                        │
                        └──► Brevo (envio de e-mails, opcional)
```

O navegador conversa só com o domínio do front. O nginx do front repassa tudo o que começa com `/api/`
para o backend. Por isso os links dos e-mails e dos certificados apontam para o endereço do front.

### Estrutura do código (backend)

```
src/main/java/br/edu/mackenzie/auditoriointeligente/
├── event/          campus, prédios, espaços, eventos e sessões (conflito de horário)
├── registration/   inscrições, fila de espera, catálogo, painel e presença
├── certificate/    certificados (emissão automática, PDF, verificação, revogação)
├── material/       materiais (slides) das sessões
├── report/         relatórios em PDF e CSV
├── notification/   notificações no sistema e e-mail
├── user/           usuários, login e papéis
├── security/       JWT, login Microsoft e permissões
└── shared/         configurações, exceções, PDF e CSV
src/main/resources/
├── application.yml          configuração (lê as variáveis de ambiente)
├── db/migration/V1..V5      criação e evolução do banco (Flyway)
└── certificado/modelo.html  modelo do certificado em PDF
```

---

## 2. Pré-requisitos

| Para | Precisa de |
|---|---|
| Publicar na Railway | Conta na Railway e o código num repositório do GitHub que a Railway consiga acessar |
| Rodar no computador | JDK 21, Maven 3.9, PostgreSQL 15 ou mais novo e Python 3 (para servir o front) |
| Rodar os testes de integração | Docker (os testes `*IT` sobem um PostgreSQL temporário) |
| Enviar e-mails (opcional) | Conta na Brevo, com chave de API e um remetente verificado |
| Login com Microsoft (opcional) | Aplicativo registrado no Microsoft Entra ID (Azure) |

---

## 3. Implantação na Railway

Siga a ordem: banco, backend e front. O backend precisa do banco para subir, e o front precisa do
endereço do backend.

### 3.1 Banco de dados

1. Crie um projeto na Railway.
2. **+ New → Database → Add PostgreSQL**.
3. Anote o nome do serviço (por padrão, `Postgres`). Ele é usado nas variáveis do backend.

Não é preciso criar tabelas: o backend cria e atualiza o banco sozinho ao subir (seção 5).

### 3.2 Backend

1. **+ New → GitHub Repo** e escolha o repositório.
2. Deixe o **Root Directory** vazio (raiz do repositório). A Railway usa o `Dockerfile` da raiz.
3. Na aba **Variables**, cadastre as variáveis da tabela abaixo.
4. Em **Settings → Networking → Generate Domain**, gere o domínio público na porta **8080**.
5. Acompanhe o deploy em **Deployments → View logs**. Ele está pronto quando aparecer:
   ```
   Successfully applied 5 migrations ... (ou "Schema ... is up to date")
   Started AuditorioInteligenteApplication
   ```

**Variáveis do backend**

| Variável | Obrigatória | Valor |
|---|:-:|---|
| `DB_URL` | Sim | `jdbc:postgresql://${{Postgres.PGHOST}}:${{Postgres.PGPORT}}/${{Postgres.PGDATABASE}}` |
| `DB_USERNAME` | Sim | `${{Postgres.PGUSER}}` |
| `DB_PASSWORD` | Sim | `${{Postgres.PGPASSWORD}}` |
| `JWT_SECRET` | Sim | Texto longo e aleatório (gerar com `openssl rand -base64 48`). Sem ele, o sistema usa um segredo de desenvolvimento que está no código |
| `APP_URL` | Sim | Endereço público do **front** (ex.: `https://astonishing-compassion-production-d800e6f5.up.railway.app`). Vai nos e-mails e no link de verificação impresso nos certificados |
| `FRONTEND_URL` | Com Microsoft | Endereço público do front. É para onde o login Microsoft devolve o usuário |
| `CORS_ORIGENS` | Não | Endereço do front. O padrão `*` também funciona, porque o front usa o backend pelo nginx |
| `BREVO_API_KEY` | Não | Chave da Brevo. Sem ela, os e-mails só aparecem no log e os avisos ficam no sininho do sistema |
| `EMAIL_REMETENTE` | Com Brevo | E-mail remetente verificado na Brevo |
| `EMAIL_REMETENTE_NOME` | Não | Nome do remetente (padrão: `Auditório Inteligente`) |
| `MICROSOFT_CLIENT_ID` | Não | Liga o botão "Entrar com Microsoft" |
| `MICROSOFT_CLIENT_SECRET` | Com Microsoft | Segredo do aplicativo no Azure |
| `MICROSOFT_TENANT` | Não | `common` (padrão), `organizations`, `consumers` ou o id do tenant |
| `JWT_EXPIRACAO_HORAS` | Não | Validade do login, em horas (padrão: 8) |

Em `${{Postgres.PGHOST}}`, `Postgres` é o nome do serviço do banco, com as mesmas letras
maiúsculas e minúsculas. O jeito mais seguro de preencher é digitar `${{` no campo de valor e escolher
na lista que a Railway mostra.

Ao usar o login Microsoft, cadastre no Azure o endereço de retorno
`https://<domínio-do-backend>/login/oauth2/code/microsoft`.

### 3.3 Front-end

1. No mesmo projeto: **+ New → GitHub Repo**, o mesmo repositório.
2. **Settings → Source → Root Directory**: `/frontend`. A Railway passa a usar o `frontend/Dockerfile`.
3. Na aba **Variables**:

   | Variável | Obrigatória | Valor |
   |---|:-:|---|
   | `API_URL` | Sim | Endereço público do backend, **sem barra no final** (ex.: `https://auditorio-inteligente-local-production.up.railway.app`) |
   | `PORT` | Recomendado | `8080` |

4. **Settings → Networking → Generate Domain**, porta **8080**.
5. Volte ao backend e confira `APP_URL` e `FRONTEND_URL` com o domínio que acabou de ser gerado.

O log do front, quando tudo dá certo, mostra:
```
config.js gerado: API em https://...
Configuration complete; ready for start up
```

### 3.4 Verificação depois da implantação

| Teste | Resultado esperado |
|---|---|
| Abrir `https://<front>/` | Tela de login |
| Abrir `https://<front>/api/certificados/verificar/TESTE` | JSON dizendo que o código não corresponde a nenhum certificado (prova que front, backend e banco se falam) |
| Abrir `https://<front>/verificar.html?codigo=TESTE` | A mesma mensagem, na página de verificação |
| Entrar com uma conta de organizador | Abas de organizador (Dashboard, Eventos, Sessões...) |

O roteiro completo de testes das funções está no documento "Roteiro de testes — Auditório Inteligente".

---

## 4. Primeiro acesso e segurança

A migração `V3` cria uma conta de **organizador** para cada integrante do grupo, com e-mails
`@auditorio.local` (ex.: `gabriel.athia@auditorio.local`). A senha inicial está documentada com o grupo.

**Logo depois da primeira implantação:**

1. Entre com cada conta de organizador e troque a senha (botão **Trocar senha** no topo).
2. Confira se `JWT_SECRET` está definido no backend.
3. Contas novas sempre começam como **Participante**. Para criar um assistente ou outro organizador,
   a pessoa cria a conta e um organizador muda o papel dela na aba **Usuários**.

Se nenhum organizador conseguir entrar, promova uma conta direto no banco (Railway → serviço do banco
→ **Data → Query**):

```sql
update usuario set papel = 'ORGANIZADOR' where lower(email) = 'email@da.pessoa';
```

Não crie usuários com `insert` no banco: a senha precisa ser gravada criptografada (BCrypt), e a tela de
cadastro faz isso.

---

## 5. Banco de dados e migrações

O Flyway aplica as migrações sozinho quando o backend sobe, em ordem, uma única vez cada.
O Hibernate só **valida** o banco (`ddl-auto: validate`): se uma entidade não bater com as tabelas, o
backend não sobe e o log diz qual coluna está errada.

| Migração | O que cria ou muda |
|---|---|
| `V1__schema_inicial` | Campus, prédio, espaço, evento e sessão; regra que impede duas sessões no mesmo espaço e horário |
| `V2__corrige_exclude_espaco_online` | Espaços online deixam de entrar na regra de conflito |
| `V3__usuarios_e_inscricoes` | Usuários, inscrições, fila de espera e notificações; contas de organizador do grupo |
| `V4__presenca_e_certificados` | Presença (código do QR Code) nas inscrições; tabela de certificados |
| `V5__materiais` | Materiais das sessões; os arquivos ficam no próprio banco |

**Regras para quem for mudar o banco:**

- Nunca altere uma migração que já rodou. Crie a próxima (`V6__descricao.sql`).
- Depois de criar uma migração, ajuste a entidade Java correspondente.

**Backup:** os arquivos de materiais ficam no banco, então um backup do PostgreSQL guarda tudo. Na
Railway, use a opção de backup do serviço do banco ou um `pg_dump` com os dados de conexão dele.

---

## 6. Atualizar o sistema

1. Faça as mudanças e os commits.
2. Envie para o repositório que a Railway acompanha. A Railway monta e publica de novo, sozinha, os
   serviços cujo código mudou.
3. Acompanhe os logs do deploy. Se houver migração nova, ela aparece no log do backend.

Para publicar uma versão: crie uma tag e um release no GitHub (como o `SPRINT4`).

---

## 7. Rodar no computador

1. Crie um banco vazio no PostgreSQL local, por exemplo `auditorio_inteligente`.
2. Na raiz do repositório, suba o backend (porta 8080):
   ```bash
   mvn spring-boot:run
   ```
   Sem variáveis, ele usa `jdbc:postgresql://localhost:5432/auditorio_inteligente`, usuário e senha
   `postgres`. Para outro banco, defina `DB_URL`, `DB_USERNAME` e `DB_PASSWORD`.
3. Em outro terminal, dentro de `frontend/`, sirva as telas:
   ```bash
   python -m http.server 5500
   ```
4. Abra http://localhost:5500. O `frontend/js/config.js` já aponta para `http://localhost:8080/api`.

A câmera do leitor de QR Code só funciona em HTTPS ou em `localhost`.

### Testes

```bash
mvn test
```
Roda os testes unitários (81 na versão final). O `pom.xml` já liga a opção que o Mockito precisa no
JDK 24 ou mais novo.

```bash
mvn verify
```
Roda também os testes de integração, que precisam do Docker aberto.

---

## 8. Configurações de comportamento

Ficam no `src/main/resources/application.yml`, em `app.*`. Mudar exige novo deploy do backend.

| Configuração | Padrão | O que controla |
|---|---|---|
| `app.presenca.antecedencia-minutos` | 30 | Quanto antes do início a presença abre |
| `app.presenca.prazo-chamada-horas` | 24 | Até quanto depois do fim a lista de chamada aceita presença |
| `app.certificado.atraso-emissao-minutos` | 60 | Quanto depois do fim da sessão o certificado sai |
| `app.certificado.intervalo-minutos` | 5 | De quanto em quanto tempo a emissão automática roda |
| `app.certificado.minimo-sessoes-evento` | 2 | Mínimo de sessões para existir certificado do evento |
| `app.certificado.instituicao` | FCI — Mackenzie | Texto do topo do certificado |
| `app.materiais.tamanho-maximo-mb` | 20 | Tamanho máximo de cada material |
| `app.materiais.extensoes` | pdf, ppt, pptx... | Tipos de arquivo aceitos nos materiais |

O fuso horário é sempre o de São Paulo, mesmo com o servidor em UTC.

---

## 9. Problemas comuns

| Sintoma | Causa | Solução |
|---|---|---|
| Build do backend falha com `class file has wrong version 65.0` | Imagem com Java 17 | O `Dockerfile` e o `pom.xml` precisam estar em Java 21 |
| Log do backend: `Connection to localhost:5432 refused` | `DB_URL` não foi definida no serviço do backend | Cadastrar `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` no serviço do **backend** |
| Log do backend: `jdbc:postgresql://:/` | Nome errado do serviço do banco dentro de `${{...}}` | Refazer as variáveis escolhendo o serviço na lista da Railway |
| Front mostra "Application failed to respond" | Porta do domínio diferente da do nginx, ou Root Directory errado | `PORT=8080`, domínio na porta 8080 e Root Directory `/frontend` |
| Log do front: `ERRO: defina a variável API_URL` | Falta `API_URL` no front | Cadastrar o endereço do backend, sem barra no final |
| Login Microsoft volta para o endereço errado | `FRONTEND_URL` vazio ou errado | Endereço do front em `FRONTEND_URL` |
| Link do certificado ou do e-mail abre a API em vez do front | `APP_URL` aponta para o backend | `APP_URL` com o endereço do front |
| Envio de material recusado acima de 1 MB | nginx antigo | Usar o `frontend/nginx/default.conf.template` desta versão (aceita até 25 MB) |
| Câmera não abre no leitor de QR Code | Site sem HTTPS ou permissão negada no celular | Usar o endereço HTTPS da Railway e liberar a câmera; ou digitar o código |
| Certificados não aparecem | A emissão espera 1 hora após o fim da sessão; o servidor gratuito pode ter dormido | Aba Certificados → "Emitir pendentes agora" |
