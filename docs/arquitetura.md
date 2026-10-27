# Arquitetura — Sistema de Gestão de Eventos e Auditórios

**Projeto:** Auditório Inteligente
**Escopo desta entrega (Sprint 2):** decisões técnicas gerais da solução e, em especial, banco de dados + cadastro de espaços, eventos e sessões, com gerenciamento de conflito de uso do espaço físico.

---

## 1. Visão geral

Arquitetura **cliente-servidor**: um backend Java expõe uma **API REST**, que fala com um banco **PostgreSQL gerenciado pelo Supabase**. O frontend (protótipo Figma → aplicação web) consome essa API.

```mermaid
flowchart LR
    FE[Frontend] -- HTTP/REST --> BE[Backend Java - Spring Boot]
    BE -- JDBC --> DB[(PostgreSQL via Supabase)]
```

---

## 2. Stack tecnológica

| Camada | Escolha | Justificativa |
|---|---|---|
| Linguagem do backend | **Java 17** | LTS, maior familiaridade do grupo. |
| Framework | **Spring Boot 3** | Padrão de mercado para APIs REST em Java; Spring Data JPA reduz boilerplate. |
| Persistência / ORM | **Spring Data JPA (Hibernate)** | Mapeamento direto das classes do Modelo de Domínio (`docs/modelo-dominio.md`). |
| Banco de dados | **PostgreSQL** | Suporta `EXCLUDE CONSTRAINT` com `btree_gist`, essencial pra regra de não permitir dois eventos no mesmo espaço/horário (RN01). |
| Provedor do banco | **Supabase** | Postgres gerenciado, gratuito para o porte do projeto, painel de administração e backups prontos. |
| Controle de schema | **Flyway** | Migrações versionadas em SQL puro — evita banco divergente entre os integrantes do grupo. |
| Build | **Maven** | Padrão do ecossistema Spring. |
| Hospedagem (backend) | **Render** (ver Seção 7) | Vercel não hospeda Spring Boot — ver risco detalhado abaixo. |
| Testes | **JUnit 5 + Mockito** (unitários) e **Testcontainers** (integração com Postgres real) | Garante que a regra de conflito funciona tanto na service quanto no banco. |

---

## 3. Modelo de dados desta entrega

### 3.1 Hierarquia de espaço físico

```
Campus (Higienópolis, Campinas, ...)
  └── Prédio (31, 33, 25, ...)
        └── Espaço físico (Auditório Rui Barbosa, salas, ...)
```

Campus e Prédio são **cadastráveis** (têm CRUD próprio), decisão tomada em conjunto com o time nesta entrega — permite adicionar novos campi/prédios sem deploy de código.

### 3.2 Espaço (Online / Físico / Híbrido)

Um único conceito de **Espaço** cobre os três casos, com campos condicionais:

| Campo | Obrigatório quando | Observação |
|---|---|---|
| `nome` | sempre | |
| `tipo` | sempre | `ONLINE`, `FISICO` ou `HIBRIDO` |
| `predio_id`, `capacidade` | tipo ≠ `ONLINE` | espaço físico/híbrido precisa estar em um prédio e ter capacidade |
| `recursos` (array) | opcional | ex.: `{multimidia, notebooks}` — múltiplos recursos por espaço, por isso é array e não enum único |
| `plataforma_online`, `link_online` | tipo ≠ `FISICO` | ex.: Teams, Google Meet |
| `status` | sempre | `ATIVO` / `INATIVO` — controlado pelo admin |

**Decisão importante:** o terceiro estado que o grupo pediu ("Ocupado") **não é armazenado no banco**. Ele é **calculado em tempo real** pela aplicação: um espaço aparece como "Ocupado" na API/tela sempre que existe uma Sessão com `periodo` contendo o instante atual (`now() <@ periodo`) — sem precisar de nenhum job ou atualização manual. `Ativo`/`Inativo` continuam sendo o único estado persistido e controlado pelo admin.

### 3.3 Evento e Sessão

- **Evento** é o guarda-chuva (ex.: "Semana da FCI"): tem apenas `titulo`, `descricao`, `data_inicio`/`data_fim` (o período geral) e `status`. **Não tem local próprio.**
- **Sessão** é quem tem local e horário de verdade (ex.: "Palestra de Segurança"), e agora suporta um **período completo** — `data_inicio + hora_inicio` até `data_fim + hora_fim` — para cobrir sessões que atravessam mais de um dia (ex.: hackathon de 2 dias).
- Cada Sessão tem um `tipo` (`PALESTRA`, `OFICINA`, `HACKATHON`, `SEMINARIO`, `WORKSHOP`, `VISITA_TECNICA`, `OUTRO`) — é um atributo da Sessão, não um novo nível de hierarquia.
- `nome_palestrante` e `nome_monitor` são **campos de texto livre** por enquanto (decisão desta entrega): ainda não existe cadastro formal de Pessoa/Palestrante/Monitor, e esses papéis continuam sendo extensão de escopo não validada pelos stakeholders (ver `docs/casos-de-uso.md`). Normalizar para uma FK de verdade é trabalho futuro, não bloqueante.

### 3.4 Reconciliação com o formulário já desenhado no Figma

O protótipo "Criar Novo Evento" tem, no mesmo formulário, campos de Local/Data/Horário/Vagas *e* uma seção separada para adicionar sessões extras. Para não exigir retrabalho de design, a regra combinada é:

> Ao criar um Evento pelo formulário, os campos do topo (Data, Início, Término, Local, Vagas) criam automaticamente **a primeira Sessão** do evento. A seção "Sub-events / Sessions" serve para adicionar sessões adicionais quando o evento tiver mais de uma (ex.: WTT/STI).

---

## 4. Gerenciamento de conflito de uso do espaço físico

Duas sessões não podem usar o **mesmo espaço**, com **período sobreposto** (RN01). Implementado em duas camadas:

1. **Camada de serviço (`SessaoService`)** — antes de salvar, consulta sessões existentes no mesmo espaço e rejeita (HTTP 409) se houver sobreposição de período, com mensagem amigável.
2. **Camada de banco (`EXCLUDE CONSTRAINT`)** — a migração Flyway (`V1__schema_inicial.sql`) cria uma coluna gerada `periodo` (`tstzrange`) e uma constraint `EXCLUDE USING gist` que impede fisicamente duas linhas com o mesmo `espaco_id` e `periodo` sobreposto — mesmo que a validação da service seja contornada (ex.: duas requisições simultâneas).

Espaços 100% online não entram nessa checagem (não faz sentido ter "conflito de sala" numa reunião do Teams).

---

## 5. Regra de exclusão/cancelamento de Evento

Decisão fechada com o time nesta entrega:

- **Evento sem nenhuma sessão já iniciada** (nenhuma sessão com `data_inicio+hora_inicio` no passado nem check-in registrado): pode ser excluído/cancelado.
  - **Se já existem inscrições**, a exclusão vira um **cancelamento** (soft delete: `status = CANCELADO` + `motivo_cancelamento` obrigatório + `cancelado_em`), e o sistema deve notificar todos os participantes inscritos informando o motivo. Os dados **não são apagados fisicamente**.
  - **Se não há nenhuma inscrição**, o hard delete é permitido (nada a perder).
- **Evento com alguma sessão já iniciada** (já rolou, teve check-in): a exclusão é **bloqueada**. Justificativa do próprio time: uma vez começado, não tem como ser desfeito, e apagar removeria certificados/registros de presença já vinculados.

Essa regra generaliza o antigo UC05 (Encerrar Evento) do `docs/casos-de-uso.md` — recomenda-se atualizar aquele documento para refletir esse detalhamento (motivo obrigatório + notificação + bloqueio pós-início).

---

## 6. Estrutura de camadas do backend

```
Controller  →  Service  →  Repository  →  Entidade (JPA) → Postgres
   (REST)      (regras        (Spring
              de negócio)     Data JPA)
```

Nomes de classes e campos seguem o vocabulário do `docs/modelo-dominio.md` e `docs/casos-de-uso.md`.

---

## 7. Hospedagem

**Vercel não hospeda Spring Boot** — o produto só roda funções serverless em Node.js, Python, Go e Ruby, não um servidor Java de longa duração.

**Decisão para a demo de produção:** hospedar o backend no **Render** (free tier, build automático via Maven, boa integração com variável de ambiente do Supabase). Alternativas avaliadas: Railway (similar, também free tier limitado) e Fly.io (mais controle, exige Dockerfile — mais trabalho pra prazo curto). O Supabase (banco) não muda independente dessa escolha. O frontend, se for uma aplicação separada (React/Next.js), pode continuar na Vercel normalmente.

---

## 8. Configuração de ambiente

| Variável | Descrição |
|---|---|
| `DATABASE_URL` | URL JDBC do Postgres do Supabase |
| `DATABASE_USERNAME` | Usuário do banco |
| `DATABASE_PASSWORD` | Senha do banco |
| `PORT` | Porta do servidor (padrão 8080; Render define automaticamente) |

Nunca commitar credenciais — sempre variáveis de ambiente.

---

## 9. Testes

- **Unitários** (`SessaoServiceTest`): validam a regra de conflito na camada de serviço, incluindo casos de borda (sessões adjacentes sem sobreposição, sessões em espaços diferentes, espaço online sem checagem).
- **Integração** (`SessaoRepositoryIT`, via Testcontainers com Postgres real): valida que a `EXCLUDE CONSTRAINT` do banco realmente rejeita um `INSERT` conflitante, mesmo pulando a camada de serviço — a defesa em profundidade.

---

## 10. Riscos e pendências

1. Hospedagem do backend ainda não provisionada de fato no Render (ver Seção 7) — pendente até a demo de segunda.
2. Autenticação/autorização não implementada nesta etapa (escopo é só cadastro).
3. `nome_palestrante`/`nome_monitor` como texto livre é uma simplificação temporária — normalizar para relação com Pessoa é dívida técnica conhecida, não bloqueante.
4. Fila de espera de inscrição, check-in e certificado seguem fora do escopo desta entrega (próximas sprints), conforme `docs/casos-de-uso.md`.

---

## 11. Como rodar localmente

```bash
export DATABASE_URL="jdbc:postgresql://<host-do-supabase>:5432/postgres"
export DATABASE_USERNAME="postgres"
export DATABASE_PASSWORD="<senha-do-projeto-supabase>"

cd backend
mvn spring-boot:run
```

A aplicação sobe em `http://localhost:8080`; o Flyway cria as tabelas automaticamente na primeira execução.
