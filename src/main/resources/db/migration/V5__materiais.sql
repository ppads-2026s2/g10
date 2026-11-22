-- Materiais das sessões (slides, apostilas...), compartilhados com os inscritos.
--
-- Os arquivos ficam no próprio banco (bytea), numa tabela separada dos dados do material:
-- listar os materiais de uma sessão nunca carrega o conteúdo, só o download carrega.
-- Assim não é preciso disco nem serviço de armazenamento extra (o disco do contêiner na
-- Railway é apagado a cada deploy; o banco já tem volume próprio).

create table material (
    id              bigint generated always as identity primary key,
    sessao_id       bigint not null references sessao(id) on delete cascade,
    titulo          varchar(200) not null,
    nome_arquivo    varchar(255) not null,
    tipo_conteudo   varchar(150) not null,
    tamanho_bytes   bigint not null,
    enviado_por_id  bigint not null references usuario(id),
    enviado_em      timestamptz not null default now(),

    constraint chk_material_tamanho check (tamanho_bytes > 0)
);

create index idx_material_sessao on material (sessao_id, enviado_em);

create table material_conteudo (
    material_id  bigint primary key references material(id) on delete cascade,
    conteudo     bytea not null
);
