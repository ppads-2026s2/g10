-- Presença nas sessões e certificados.
--
-- Presença: é um fato da inscrição (1:1), então fica em colunas da própria tabela inscricao.
--   - codigo_checkin: vai dentro do QR Code que o aluno mostra na porta. É um UUID aleatório
--     (e não o id da inscrição) para ninguém conseguir adivinhar o código de outra pessoa.
--   - presente_em / presenca_registrada_por_id: quando e por quem a presença foi registrada
--     (leitura do QR ou lista de chamada).
--
-- Certificados: um por inscrição com presença (tipo SESSAO) e um por evento para quem esteve
-- presente em todas as sessões dele (tipo EVENTO). Os dados impressos são copiados no momento
-- da emissão: se a sessão for editada depois, o certificado já emitido não muda.

-- ============================================================
-- PRESENÇA
-- ============================================================
alter table inscricao
    add column codigo_checkin             uuid not null default gen_random_uuid(),
    add column presente_em                timestamptz,
    add column presenca_registrada_por_id bigint references usuario(id);

create unique index uk_inscricao_codigo_checkin on inscricao (codigo_checkin);

alter table inscricao
    -- Sem conta não há presença (e, portanto, não há certificado).
    add constraint chk_inscricao_presenca_tem_usuario
        check (presente_em is null or usuario_id is not null),
    add constraint chk_inscricao_presenca_tem_responsavel
        check (presente_em is null or presenca_registrada_por_id is not null);

create index idx_inscricao_presenca on inscricao (sessao_id) where presente_em is not null;

-- ============================================================
-- CERTIFICADO
-- ============================================================
create type tipo_certificado as enum ('SESSAO', 'EVENTO');

create table certificado (
    id                    bigint generated always as identity primary key,
    tipo                  tipo_certificado not null,
    -- Código de verificação impresso no PDF (ex.: "7K3Q-9M2X-HD4P").
    codigo                varchar(20) not null,

    usuario_id            bigint not null references usuario(id),
    evento_id             bigint not null references evento(id),
    sessao_id             bigint references sessao(id),
    inscricao_id          bigint references inscricao(id),

    -- Dados congelados no momento da emissão.
    nome_participante     varchar(150) not null,
    email_participante    varchar(254) not null,
    titulo_evento         varchar(200) not null,
    titulo_sessao         varchar(200),
    tipo_sessao           varchar(40),
    nome_palestrante      varchar(200),
    data_inicio           date not null,
    data_fim              date not null,
    carga_horaria_minutos integer not null,

    emitido_em            timestamptz not null default now(),
    revogado_em           timestamptz,
    revogado_por_id       bigint references usuario(id),
    motivo_revogacao      text,

    constraint chk_certificado_sessao
        check (tipo <> 'SESSAO' or (sessao_id is not null and inscricao_id is not null and titulo_sessao is not null)),
    constraint chk_certificado_evento
        check (tipo <> 'EVENTO' or (sessao_id is null and inscricao_id is null)),
    constraint chk_certificado_periodo check (data_fim >= data_inicio),
    constraint chk_certificado_carga_horaria check (carga_horaria_minutos > 0),
    constraint chk_certificado_revogacao
        check (revogado_em is null or (motivo_revogacao is not null and revogado_por_id is not null))
);

create unique index uk_certificado_codigo on certificado (codigo);
-- No máximo um certificado por inscrição (RN10). Revogado continua contando: não é reemitido.
create unique index uk_certificado_inscricao on certificado (inscricao_id) where inscricao_id is not null;
-- No máximo um certificado de evento por pessoa e evento.
create unique index uk_certificado_evento_usuario on certificado (evento_id, usuario_id) where tipo = 'EVENTO';

create index idx_certificado_usuario on certificado (usuario_id, emitido_em desc);
create index idx_certificado_evento on certificado (evento_id);
