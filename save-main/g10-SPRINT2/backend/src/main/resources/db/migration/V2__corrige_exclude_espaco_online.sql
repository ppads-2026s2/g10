-- BUG (sprint 2, achado em teste manual): a EXCLUDE constraint original só ignorava
-- sessão sem espaço nenhum (espaco_id is not null), mas não ignorava espaços do tipo
-- ONLINE — que, pela regra de negócio (Espaco.participaDeChecagemDeConflito() /
-- SessaoService), não devem entrar na checagem de conflito de horário/local físico.
--
-- Uma EXCLUDE constraint não pode consultar outra tabela no predicado WHERE (não há
-- join/subquery), então precisamos de uma cópia local (participa_de_conflito) mantida
-- pela aplicação a cada criação/atualização de sessão, espelhando
-- espaco.participaDeChecagemDeConflito() no momento do salvamento.

alter table sessao
    add column participa_de_conflito boolean not null default true;

alter table sessao
    drop constraint excl_sessao_conflito_espaco;

alter table sessao
    add constraint excl_sessao_conflito_espaco
        exclude using gist (espaco_id with =, periodo with &&)
        where (espaco_id is not null and participa_de_conflito);

update sessao s
   set participa_de_conflito = false
  from espaco e
 where s.espaco_id = e.id
   and e.tipo = 'ONLINE';