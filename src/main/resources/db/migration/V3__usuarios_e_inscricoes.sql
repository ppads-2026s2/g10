-- ============================================================
-- SPRINT 3 — Usuários, inscrições por sessão, fila de espera e notificações
-- ============================================================
-- Decisões principais (detalhes em docs/modelo-dominio.md e docs/arquitetura.md):
--  - Inscrição é POR SESSÃO (não por evento): é a sessão que tem horário, espaço e vagas.
--  - Fila de espera não é uma tabela separada: é a inscrição com status EM_ESPERA,
--    ordenada pela data de entrada (criada_em) — RN05.
--  - Duplicidade (RN06) é barrada em duas camadas: na service (mensagem amigável) e
--    por índices únicos parciais aqui no banco (garantia mesmo com duplo clique ou
--    duas requisições simultâneas).
--  - Capacidade é garantida bloqueando a linha da sessão (SELECT ... FOR UPDATE) durante
--    a inscrição/cancelamento, para que duas pessoas não fiquem com a "última vaga".

-- ============================================================
-- USUARIO
-- ============================================================
create type papel_usuario as enum ('ORGANIZADOR', 'ASSISTENTE', 'PARTICIPANTE');

create table usuario (
    id              bigint generated always as identity primary key,
    nome            varchar(150) not null,
    email           varchar(254) not null,
    -- BCrypt. Nulo para quem só entra com a conta Microsoft (SSO).
    senha_hash      varchar(100),
    -- Identificador estável da conta Microsoft (claim "oid" do Entra ID).
    microsoft_id    varchar(100),
    papel           papel_usuario not null default 'PARTICIPANTE',
    criado_em       timestamptz not null default now(),

    constraint chk_usuario_tem_forma_de_login
        check (senha_hash is not null or microsoft_id is not null)
);

-- E-mail único sem diferenciar maiúsculas/minúsculas.
create unique index uk_usuario_email on usuario (lower(email));
create unique index uk_usuario_microsoft_id on usuario (microsoft_id) where microsoft_id is not null;

-- ============================================================
-- INSCRICAO (inclui a fila de espera)
-- ============================================================
create type status_inscricao as enum ('CONFIRMADA', 'EM_ESPERA', 'CANCELADA');

create table inscricao (
    id                  bigint generated always as identity primary key,
    sessao_id           bigint not null references sessao(id) on delete cascade,

    -- Quem se inscreveu. Nulo só para "extra" de quem não tem conta: nesse caso o
    -- assistente informa nome e e-mail na hora (porta do evento).
    usuario_id          bigint references usuario(id),
    nome_externo        varchar(150),
    email_externo       varchar(254),

    status              status_inscricao not null,

    -- Inscrição feita pelo assistente depois do início da sessão (vaga que sobrou).
    extra               boolean not null default false,
    registrada_por_id   bigint references usuario(id),

    -- Ordem da fila de espera = ordem de chegada.
    criada_em           timestamptz not null default now(),
    confirmada_em       timestamptz,
    cancelada_em        timestamptz,

    constraint chk_inscricao_identifica_participante
        check (usuario_id is not null or (nome_externo is not null and email_externo is not null)),
    constraint chk_inscricao_cancelada_tem_data
        check (status <> 'CANCELADA' or cancelada_em is not null),
    constraint chk_inscricao_extra_tem_responsavel
        check (not extra or registrada_por_id is not null)
);

-- RN06: a mesma pessoa não pode ter duas inscrições ativas (confirmada ou na fila) na mesma sessão.
-- Inscrições canceladas não contam — a pessoa pode se inscrever de novo depois de cancelar.
create unique index uk_inscricao_ativa_usuario
    on inscricao (sessao_id, usuario_id)
    where status <> 'CANCELADA' and usuario_id is not null;

create unique index uk_inscricao_ativa_externo
    on inscricao (sessao_id, lower(email_externo))
    where status <> 'CANCELADA' and email_externo is not null;

create index idx_inscricao_sessao_status on inscricao (sessao_id, status, criada_em);
create index idx_inscricao_usuario on inscricao (usuario_id);

-- ============================================================
-- NOTIFICACAO (avisos dentro do sistema — o e-mail é enviado à parte)
-- ============================================================
create table notificacao (
    id          bigint generated always as identity primary key,
    usuario_id  bigint not null references usuario(id) on delete cascade,
    titulo      varchar(200) not null,
    mensagem    text not null,
    lida        boolean not null default false,
    criada_em   timestamptz not null default now()
);

create index idx_notificacao_usuario on notificacao (usuario_id, lida, criada_em desc);

-- ============================================================
-- CONTAS FIXAS DE ORGANIZADOR (uma por integrante do grupo)
-- ============================================================
-- Senha inicial de todas: Organizador@2026  (hash BCrypt abaixo).
-- TROQUE a senha no primeiro acesso (menu do usuário > Trocar senha).
-- Quem preferir entrar com a conta Microsoft pode: depois de entrar uma vez pelo
-- botão "Entrar com Microsoft", um organizador promove essa conta na aba Usuários.
insert into usuario (nome, email, senha_hash, papel) values
    ('Henrique Storai',   'henrique.storai@auditorio.local',   '$2a$10$hYNqnhGBwYXvLpQxbACAtOYO/2qgQJVDWxnL6knimKYr3S2vTmQCq', 'ORGANIZADOR'),
    ('Pedro Kihara',      'pedro.kihara@auditorio.local',      '$2a$10$hYNqnhGBwYXvLpQxbACAtOYO/2qgQJVDWxnL6knimKYr3S2vTmQCq', 'ORGANIZADOR'),
    ('Gabriel Athia',     'gabriel.athia@auditorio.local',     '$2a$10$hYNqnhGBwYXvLpQxbACAtOYO/2qgQJVDWxnL6knimKYr3S2vTmQCq', 'ORGANIZADOR'),
    ('André Contarelli',  'andre.contarelli@auditorio.local',  '$2a$10$hYNqnhGBwYXvLpQxbACAtOYO/2qgQJVDWxnL6knimKYr3S2vTmQCq', 'ORGANIZADOR'),
    ('Gabriel Gabriel',   'gabriel.gabriel@auditorio.local',   '$2a$10$hYNqnhGBwYXvLpQxbACAtOYO/2qgQJVDWxnL6knimKYr3S2vTmQCq', 'ORGANIZADOR');
