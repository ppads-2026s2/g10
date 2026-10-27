-- V1: Schema inicial do cadastro (espaços, eventos, sessões)
-- Auditório Inteligente — Sprint 2
--
-- Decisões registradas em docs/arquitetura.md:
--  - Campus e Prédio são entidades cadastráveis (CRUD próprio).
--  - Espaço tem tipo ONLINE / FISICO / HIBRIDO; campos físicos ficam nulos para espaço 100% online.
--  - Status do Espaço: ATIVO / INATIVO são controlados pelo admin; "OCUPADO" é calculado em tempo
--    real pela aplicação (existe sessão em andamento agora), não fica armazenado em coluna.
--  - Sessão carrega período completo (data_inicio+hora_inicio até data_fim+hora_fim), permitindo
--    sessões que atravessam mais de um dia (ex.: hackathon de 2 dias).
--  - Palestrante e Monitor são campos de texto livre por enquanto (ainda não são cadastros formais).
--  - Evento não tem local próprio — local pertence à Sessão.
--  - Conflito de horário/local é garantido em duas camadas: validação na service (mensagem amigável)
--    e constraint EXCLUDE no banco (defesa contra concorrência).

create extension if not exists btree_gist;

-- ============================================================
-- CAMPUS
-- ============================================================
create table campus (
    id          bigint generated always as identity primary key,
    nome        varchar(120) not null unique,
    cidade      varchar(120),
    ativo       boolean not null default true,
    criado_em   timestamptz not null default now()
);

-- ============================================================
-- PREDIO
-- ============================================================
create table predio (
    id          bigint generated always as identity primary key,
    campus_id   bigint not null references campus(id),
    nome        varchar(120) not null,
    ativo       boolean not null default true,
    criado_em   timestamptz not null default now(),
    unique (campus_id, nome)
);

-- ============================================================
-- ESPACO (Local do Modelo de Domínio)
-- ============================================================
create type tipo_espaco as enum ('ONLINE', 'FISICO', 'HIBRIDO');
create type status_espaco as enum ('ATIVO', 'INATIVO'); -- "OCUPADO" é computado, não armazenado

create table espaco (
    id                  bigint generated always as identity primary key,
    nome                varchar(150) not null,
    tipo                tipo_espaco not null,

    -- Campos físicos (obrigatórios quando tipo = FISICO ou HIBRIDO)
    predio_id           bigint references predio(id),
    capacidade          integer,
    recursos            text[] not null default '{}', -- ex.: {multimidia, notebooks, laboratorio}

    -- Campos online (obrigatórios quando tipo = ONLINE ou HIBRIDO)
    plataforma_online   varchar(80),  -- ex.: 'Teams', 'Google Meet'
    link_online          varchar(500),

    status              status_espaco not null default 'ATIVO',
    observacao          text, -- caixa de observação/detalhes (ex.: motivo de estar em reforma)

    criado_em           timestamptz not null default now(),

    constraint chk_espaco_fisico_tem_predio
        check (tipo = 'ONLINE' or predio_id is not null),
    constraint chk_espaco_fisico_tem_capacidade
        check (tipo = 'ONLINE' or capacidade is not null),
    constraint chk_espaco_online_tem_plataforma
        check (tipo = 'FISICO' or plataforma_online is not null),
    constraint chk_capacidade_positiva
        check (capacidade is null or capacidade > 0)
);

create index idx_espaco_predio on espaco (predio_id);

-- ============================================================
-- EVENTO
-- ============================================================
create type status_evento as enum ('ABERTO', 'ENCERRADO', 'CANCELADO');

create table evento (
    id                     bigint generated always as identity primary key,
    titulo                 varchar(200) not null,
    descricao              text,
    data_inicio            date not null,
    data_fim               date not null,
    status                 status_evento not null default 'ABERTO',

    -- Preenchidos somente quando o evento é cancelado (ver regra de negócio no arquitetura.md):
    motivo_cancelamento    text,
    cancelado_em           timestamptz,

    criado_em              timestamptz not null default now(),

    constraint chk_evento_periodo_valido check (data_fim >= data_inicio),
    constraint chk_evento_cancelamento_tem_motivo
        check (status <> 'CANCELADO' or motivo_cancelamento is not null)
);

-- ============================================================
-- SESSAO (Subevento do Modelo de Domínio)
-- ============================================================
create type tipo_sessao as enum ('PALESTRA', 'OFICINA', 'HACKATHON', 'SEMINARIO', 'WORKSHOP', 'VISITA_TECNICA', 'OUTRO');

create table sessao (
    id                  bigint generated always as identity primary key,
    evento_id           bigint not null references evento(id) on delete cascade,
    titulo              varchar(200) not null,
    descricao           text,
    tipo                tipo_sessao not null default 'OUTRO',

    data_inicio         date not null,
    hora_inicio         time not null,
    data_fim            date not null,
    hora_fim            time not null,

    espaco_id           bigint references espaco(id), -- nulo só é aceitável se o espaço for 100% online e ainda não atribuído
    nome_palestrante    varchar(200),
    nome_monitor        varchar(200),
    vagas               integer not null,

    -- Coluna gerada só para viabilizar a EXCLUDE constraint (intervalo de tempo do evento).
    -- Usa tsrange (sem timezone), não tstzrange: o cast timestamp -> timestamptz depende do
    -- fuso da sessão (STABLE), e uma coluna gerada exige uma expressão IMMUTABLE. Como o
    -- restante do sistema (entidade Sessao em Java) já trabalha com LocalDateTime sem timezone,
    -- tsrange também é o tipo mais consistente aqui.
    periodo             tsrange generated always as (
                            tsrange(
                                (data_inicio + hora_inicio),
                                (data_fim + hora_fim),
                                '[)'
                            )
                        ) stored,

    criado_em           timestamptz not null default now(),

    constraint chk_sessao_periodo_valido
        check ((data_fim + hora_fim) > (data_inicio + hora_inicio)),
    constraint chk_sessao_vagas_positivas
        check (vagas > 0),

    -- Camada 2 de defesa contra conflito de horário: nenhum espaço físico pode ter duas sessões
    -- com período sobreposto. Espaços 100% online (espaco_id nulo ou plataforma sem limite de
    -- capacidade física) não entram nessa checagem.
    constraint excl_sessao_conflito_espaco
        exclude using gist (espaco_id with =, periodo with &&)
        where (espaco_id is not null)
);

create index idx_sessao_evento on sessao (evento_id);
create index idx_sessao_espaco on sessao (espaco_id);
