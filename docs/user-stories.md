**User Stories --- Projeto Auditório Inteligente**

Prioridade conforme MoSCoW: **Must** (essencial), **Should**
(importante, não bloqueante), **Could** (desejável), **Won\'t** (fora
deste ciclo).

**1. Administrador / Organizador**

**US01 --- Cadastrar local/auditório**

Como administrador/organizador, quero cadastrar um local com nome,
capacidade e localização para que ele possa ser associado a eventos
futuros.

**Critérios de aceitação:**

-   Fluxo principal: ao preencher nome, capacidade e localização, o
    local é salvo e passa a aparecer na lista de locais disponíveis para
    associação a eventos.

-   Alternativo: é possível editar ou desativar um local já cadastrado.

-   Erro/impedimento: não é possível salvar sem nome ou sem capacidade
    informada (capacidade deve ser um número maior que zero).

-   Regra de negócio: um local desativado não pode ser selecionado na
    criação de novos eventos.

-   Permissão: apenas usuários com perfil Administrador/Organizador têm
    acesso a esta tela.

**Prioridade:** Must

**Telas/fluxos relacionados:** Cadastro de local, Lista de locais

**US02 --- Consultar disponibilidade de locais**

Como administrador/organizador, quero consultar quais locais estão
disponíveis para uma data, horário e capacidade desejada para escolher
um espaço compatível com o evento que estou planejando.

**Critérios de aceitação:**

-   Fluxo principal: ao informar data, intervalo de horário e
    (opcionalmente) capacidade mínima, o sistema retorna apenas locais
    livres e compatíveis.

-   Alternativo: se nenhuma capacidade for informada, o sistema retorna
    todos os locais livres no horário.

-   Erro/impedimento: se não houver local compatível, o sistema informa
    claramente a ausência de opções (não retorna lista vazia sem
    explicação).

-   Regra de negócio (RN01, RN02): locais com conflito de horário ou
    capacidade insuficiente não podem ser exibidos como disponíveis.

-   Permissão: funcionalidade restrita ao Administrador/Organizador.

**Prioridade:** Must

**Telas/fluxos relacionados:** Consulta de disponibilidade

**US03 --- Criar evento**

Como administrador/organizador, quero criar um evento com título,
descrição, data, horário, local e número de vagas para disponibilizá-lo
aos participantes.

**Critérios de aceitação:**

-   Fluxo principal: ao preencher todos os campos obrigatórios e
    selecionar um local disponível, o evento é criado com status
    \"aberto\".

-   Alternativo: é possível criar um evento com subeventos vinculados
    (ex.: palestras dentro de uma semana temática).

-   Erro/impedimento: não é possível salvar sem título, data, horário,
    local ou vagas; o sistema não permite salvar campos de data/hora
    inconsistentes (término antes do início).

-   Regra de negócio (RN01): o sistema impede a criação de um evento em
    um local já ocupado no mesmo horário.

-   Permissão: apenas Administrador/Organizador cria eventos.

**Prioridade:** Must

**Telas/fluxos relacionados:** Cadastro de evento, Cadastro de subevento

**US04 --- Editar ou encerrar evento**

Como administrador/organizador, quero editar informações de um evento ou
encerrá-lo para manter os dados atualizados e impedir novas inscrições
quando necessário.

**Critérios de aceitação:**

-   Fluxo principal: alterações em data, horário, local ou vagas são
    salvas e refletidas imediatamente no catálogo.

-   Alternativo: encerrar um evento muda seu status para \"encerrado\",
    ainda permitindo consulta histórica.

-   Erro/impedimento: não é permitido reduzir vagas para um número menor
    que o total de inscrições já confirmadas.

-   Regra de negócio (RN03): não é possível reabrir vagas de forma que
    ultrapassem a capacidade do local.

-   Permissão: apenas Administrador/Organizador.

**Prioridade:** Must

**Telas/fluxos relacionados:** Edição de evento

**US05 --- Ajustar quantidade de vagas de um evento**

Como administrador/organizador, quero aumentar ou reduzir o número de
vagas de um evento para adequar a oferta à demanda real e à capacidade
do local.

**Critérios de aceitação:**

-   Fluxo principal: ao aumentar vagas, participantes em fila de espera
    são promovidos automaticamente respeitando a ordem de entrada
    (RN05).

-   Alternativo: ao reduzir vagas, o sistema impede que o novo valor
    fique abaixo do número de inscrições já confirmadas.

-   Erro/impedimento: tentativa de definir vagas negativas é bloqueada
    com mensagem de erro.

-   Regra de negócio (RN02, RN03): o novo número de vagas não pode
    ultrapassar a capacidade do local associado.

-   Permissão: apenas Administrador/Organizador.

**Prioridade:** Must

**Telas/fluxos relacionados:** Edição de evento, Painel administrativo

**US06 --- Acompanhar inscritos, vagas e fila de espera**

Como administrador/organizador, quero visualizar a lista de inscritos,
vagas restantes e participantes em fila de espera para acompanhar a
operação do evento em tempo real.

**Critérios de aceitação:**

-   Fluxo principal: a tela exibe contagens de vagas, inscritos
    confirmados, pessoas em espera, presenças e certificados emitidos.

-   Alternativo: é possível filtrar a lista por status (confirmado, em
    espera, cancelado, concluído).

-   Erro/impedimento: se o evento não tiver inscritos, a tela informa
    \"nenhuma inscrição registrada\" em vez de erro.

-   Regra de negócio: os números exibidos devem sempre refletir o estado
    atual e consistente das inscrições (sem duplicidade --- RN06).

-   Permissão: apenas Administrador/Organizador.

**Prioridade:** Must

**Telas/fluxos relacionados:** Painel administrativo do evento

**US07 --- Validar check-in de participantes**

Como administrador/organizador, quero validar o identificador de
check-in (QR Code ou crachá) de um participante para registrar sua
presença no evento.

**Critérios de aceitação:**

-   Fluxo principal: ao validar um identificador de inscrição
    confirmada, o sistema registra presença e horário, informando
    \"check-in aceito\".

-   Alternativo: quando disponível, o check-in é feito preferencialmente
    pelo chip do crachá do aluno.

-   Erro/impedimento: identificador de participante não inscrito no
    evento é rejeitado com mensagem clara; identificador já utilizado é
    rejeitado (RN08).

-   Regra de negócio (RN07): somente inscrições confirmadas podem gerar
    check-in válido.

-   Permissão: Administrador/Organizador (e, quando aplicável,
    Ajudante/Monitor autorizado --- ver US22).

**Prioridade:** Must

**Telas/fluxos relacionados:** Tela de check-in / leitura de QR Code

**US08 --- Emitir e gerenciar certificados**

Como administrador/organizador, quero que o sistema gere certificados
automaticamente para quem teve presença registrada para reduzir o
esforço manual de emissão.

**Critérios de aceitação:**

-   Fluxo principal: após o check-in, o certificado é gerado com nome,
    evento, data, carga horária e código único de verificação.

-   Alternativo: o administrador pode conferir a validade de um
    certificado a partir do código de verificação.

-   Erro/impedimento: participante sem presença registrada não pode ter
    certificado emitido (RN09).

-   Regra de negócio (RN10): cada certificado possui identificador único
    e não duplicável.

-   Permissão: emissão automática pelo sistema; conferência de validade
    disponível ao Administrador/Organizador.

**Prioridade:** Must

**Telas/fluxos relacionados:** Emissão de certificado, Conferência de
código

**US09 --- Visualizar dashboard de eventos**

Como administrador/organizador, quero visualizar um painel com
indicadores consolidados dos eventos (vagas, presença, certificados
emitidos) para ter mais efetividade na gestão e prestar contas aos
stakeholders (Direção e Coordenação de Extensão).

**Critérios de aceitação:**

-   Fluxo principal: o painel exibe, por evento ou por período, número
    de inscritos, presenças, taxa de comparecimento e certificados
    emitidos.

-   Alternativo: é possível filtrar por tipo de evento (WTT/STI,
    oficinas, AI Talks, seminários etc.).

-   Erro/impedimento: se não houver dados no período selecionado, o
    painel exibe estado vazio informativo.

-   Regra de negócio: os dados exibidos devem ser consistentes com os
    registros de presença e certificação.

-   Permissão: apenas Administrador/Organizador.

**Prioridade:** Should

**Telas/fluxos relacionados:** Dashboard administrativo

**US10 --- Armazenar evidências do evento**

Como administrador/organizador, quero anexar evidências do evento
(fotos, listas de presença assinadas, materiais) para manter um
histórico auditável exigido pelos stakeholders.

**Critérios de aceitação:**

-   Fluxo principal: é possível anexar arquivos a um evento já criado ou
    encerrado.

-   Alternativo: os anexos ficam disponíveis para consulta posterior
    vinculados ao evento correspondente.

-   Erro/impedimento: tipos de arquivo não suportados ou tamanho
    excessivo são rejeitados com mensagem clara.

-   Regra de negócio: evidências só podem ser anexadas por quem
    criou/administra o evento.

-   Permissão: apenas Administrador/Organizador.

**Prioridade:** Should

**Telas/fluxos relacionados:** Detalhe do evento --- anexos

**US11 --- Atribuir papéis de apoio ao evento (palestrante, mestre de
cerimônia, monitor)**

Como administrador/organizador, quero designar quem atuará como
palestrante, mestre de cerimônia ou monitor em um evento para que essas
pessoas tenham acesso às informações e permissões adequadas ao seu
papel.

**Critérios de aceitação:**

-   Fluxo principal: ao criar/editar um evento, o administrador associa
    pessoas cadastradas aos papéis de palestrante, mestre de cerimônia e
    monitor.

-   Alternativo: uma mesma pessoa pode ser designada para mais de um
    evento.

-   Erro/impedimento: não é possível associar um papel a uma pessoa sem
    cadastro no sistema.

-   Regra de negócio: cada papel designado passa a ter as permissões
    correspondentes apenas para o(s) evento(s) em que foi associado.

-   Permissão: apenas Administrador/Organizador.

**Prioridade:** Should

**Telas/fluxos relacionados:** Cadastro de evento --- equipe do evento

**2. Participante (aluno/convidado)**

**US12 --- Consultar catálogo de eventos**

Como participante, quero visualizar os eventos disponíveis com data,
horário, local e situação das vagas para decidir em quais quero me
inscrever.

**Critérios de aceitação:**

-   Fluxo principal: a lista exibe todos os eventos abertos, com
    informações suficientes para decisão de inscrição.

-   Alternativo: é possível acessar os detalhes de um evento e de seus
    subeventos, quando existirem.

-   Erro/impedimento: se não houver eventos abertos no momento, a tela
    informa isso claramente.

-   Regra de negócio: eventos encerrados, fechados ou já realizados não
    aparecem como disponíveis para inscrição.

-   Permissão: acessível a qualquer participante autenticado.

**Prioridade:** Must

**Telas/fluxos relacionados:** Catálogo de eventos, Detalhe do evento

**US13 --- Inscrever-se em um evento**

Como participante, quero me inscrever em um evento para reservar minha
vaga.

**Critérios de aceitação:**

-   Fluxo principal: ao confirmar a inscrição em um evento com vagas
    disponíveis, o sistema confirma imediatamente e o evento passa a
    aparecer na área do participante.

-   Alternativo: se as vagas estiverem esgotadas, o participante é
    direcionado à fila de espera (ver US15).

-   Erro/impedimento: o sistema impede inscrição duplicada da mesma
    pessoa no mesmo evento (RN06) e bloqueia inscrição em eventos
    encerrados/realizados.

-   Regra de negócio (RN03): o número de confirmados nunca ultrapassa o
    total de vagas do evento.

-   Permissão: qualquer participante autenticado (aluno de graduação,
    EaD, lato, stricto ou de outros cursos/convidado).

**Prioridade:** Must

**Telas/fluxos relacionados:** Detalhe do evento --- inscrição

**US14 --- Cancelar inscrição**

Como participante, quero cancelar minha inscrição em um evento quando
não puder mais comparecer para liberar a vaga a outra pessoa.

**Critérios de aceitação:**

-   Fluxo principal: ao cancelar, a inscrição muda para status
    \"cancelado\" e a vaga é liberada.

-   Alternativo: se houver fila de espera, o próximo participante
    elegível é promovido automaticamente (RN05).

-   Erro/impedimento: não é possível cancelar uma inscrição já concluída
    (evento já realizado com presença registrada).

-   Regra de negócio: o cancelamento deve respeitar eventuais prazos
    definidos pelo organizador, quando aplicável.

-   Permissão: o participante só pode cancelar sua própria inscrição.

**Prioridade:** Must

**Telas/fluxos relacionados:** Área do participante --- minhas
inscrições

**US15 --- Entrar em fila de espera**

Como participante, quero entrar em uma fila de espera quando um evento
estiver lotado para ser promovido automaticamente caso surja uma vaga.

**Critérios de aceitação:**

-   Fluxo principal: ao tentar se inscrever em evento lotado (com fila
    habilitada), o participante entra na fila e visualiza sua
    posição/status \"em espera\".

-   Alternativo: quando uma vaga é liberada, o primeiro da fila é
    promovido automaticamente e notificado do novo status.

-   Erro/impedimento: se a fila de espera não estiver habilitada para o
    evento, o sistema informa que não há vagas nem fila disponível.

-   Regra de negócio (RN04, RN05): a ordem de entrada na fila deve ser
    preservada na promoção.

-   Permissão: qualquer participante autenticado.

**Prioridade:** Must

**Telas/fluxos relacionados:** Detalhe do evento --- fila de espera

**US16 --- Consultar minhas inscrições (área do participante)**

Como participante, quero consultar todas as minhas inscrições e seus
status para acompanhar minha participação nos eventos.

**Critérios de aceitação:**

-   Fluxo principal: a tela lista todas as inscrições do participante
    com status (confirmado, em fila de espera, cancelado, concluído).

-   Alternativo: é possível acessar, a partir dessa tela, o check-in e
    os certificados de cada evento, quando cabível.

-   Erro/impedimento: se não houver inscrições, a tela exibe uma
    mensagem informativa (não um erro).

-   Regra de negócio: cada participante só visualiza suas próprias
    inscrições.

-   Permissão: acesso restrito ao próprio participante autenticado.

**Prioridade:** Must

**Telas/fluxos relacionados:** Área do participante

**US17 --- Realizar check-in no evento**

Como participante, quero apresentar meu identificador de check-in (QR
Code ou crachá) no evento para confirmar minha presença.

**Critérios de aceitação:**

-   Fluxo principal: cada inscrição confirmada gera um identificador
    individual (QR Code ou uso do chip do crachá) que pode ser
    apresentado no evento.

-   Alternativo: o identificador pode ser acessado a qualquer momento
    antes do evento pela área do participante.

-   Erro/impedimento: um identificador já utilizado não pode gerar novo
    check-in (RN08); identificador de quem não está inscrito é
    rejeitado.

-   Regra de negócio (RN07): apenas inscrições confirmadas possuem
    check-in válido.

-   Permissão: cada participante só acessa seu próprio identificador.

**Prioridade:** Must

**Telas/fluxos relacionados:** Área do participante --- QR Code de
check-in

**US18 --- Acessar certificado de participação**

Como participante, quero acessar meu certificado após o evento para
comprovar minha participação e utilizá-lo em atividades
complementares/APO.

**Critérios de aceitação:**

-   Fluxo principal: após presença registrada, o certificado fica
    disponível para download/consulta na área do participante.

-   Alternativo: o certificado contém código único que pode ser
    conferido pela organização.

-   Erro/impedimento: participante sem presença registrada não visualiza
    certificado disponível para aquele evento (RN09).

-   Regra de negócio (RN10): o certificado deve conter nome, evento,
    data e carga horária.

-   Permissão: cada participante só acessa seus próprios certificados.

**Prioridade:** Must

**Telas/fluxos relacionados:** Área do participante --- certificados

**US19 --- Consultar pontuação de atividades complementares / APO**

Como participante, quero consultar a pontuação acumulada de atividades
complementares (ou APO, no caso de Stricto Sensu) a partir dos eventos
que participei para acompanhar meu aproveitamento.

**Critérios de aceitação:**

-   Fluxo principal: a tela soma a pontuação/carga horária dos
    certificados obtidos, categorizada por tipo de atividade.

-   Alternativo: alunos de Stricto Sensu visualizam a pontuação sob a
    nomenclatura APO; demais alunos, como atividade complementar (AC).

-   Erro/impedimento: se não houver certificados, a pontuação exibida é
    zero, com mensagem explicativa.

-   Regra de negócio: a pontuação só considera eventos com presença e
    certificado emitidos.

-   Permissão: cada participante só visualiza sua própria pontuação.

**Prioridade:** Should

**Telas/fluxos relacionados:** Área do participante --- pontuação AC/APO

**3. Ajudante / Monitor / Voluntário**

Perfil não descrito no documento de Visão e Escopo original. Sugestão de
escopo mínimo: apoio operacional em campo, com permissões limitadas a
eventos em que foi designado.

**US20 --- Consultar eventos em que estou escalado**

Como ajudante/monitor/voluntário, quero visualizar os eventos em que fui
designado para apoiar para me organizar e saber onde preciso estar.

**Critérios de aceitação:**

-   Fluxo principal: a tela lista apenas os eventos nos quais essa
    pessoa foi associada como monitor/voluntário (ver US11).

-   Alternativo: cada evento exibe data, horário, local e responsável
    (administrador/organizador).

-   Erro/impedimento: se não houver eventos atribuídos, a tela informa
    isso claramente.

-   Regra de negócio: monitor não visualiza eventos nos quais não foi
    designado.

-   Permissão: acesso restrito ao próprio usuário monitor.

**Prioridade:** Should

**Telas/fluxos relacionados:** Área do monitor --- minhas escalas

**US21 --- Validar check-in de participantes em campo**

Como ajudante/monitor/voluntário, quero validar o identificador de
check-in dos participantes no evento em que estou apoiando para agilizar
a entrada e reduzir a fila no credenciamento.

**Critérios de aceitação:**

-   Fluxo principal: ao validar um identificador de inscrição confirmada
    do evento designado, o sistema registra presença e horário.

-   Alternativo: múltiplos monitores podem validar check-ins
    simultaneamente no mesmo evento.

-   Erro/impedimento: identificador já utilizado é rejeitado (RN08);
    identificador de evento diferente do designado ao monitor é
    rejeitado.

-   Regra de negócio (RN07): a permissão de check-in do monitor vale
    apenas para o(s) evento(s) em que foi designado.

-   Permissão: restrita a monitores designados para aquele evento
    específico.

**Prioridade:** Should

**Telas/fluxos relacionados:** Tela de check-in (modo monitor)

**US22 --- Consultar lista de inscritos do evento apoiado**

Como ajudante/monitor/voluntário, quero consultar a lista de inscritos
do evento que estou apoiando para conferir nomes e situação de presença
durante o credenciamento.

**Critérios de aceitação:**

-   Fluxo principal: a lista exibe nome, status da inscrição
    (confirmado/em espera) e status de presença, apenas do evento
    designado.

-   Alternativo: é possível buscar um inscrito específico por nome.

-   Erro/impedimento: monitor não consegue acessar lista de evento no
    qual não foi designado (acesso negado).

-   Regra de negócio: dados exibidos limitados às informações
    necessárias à operação (sem dados sensíveis adicionais).

-   Permissão: restrita a monitores designados para aquele evento.

**Prioridade:** Could

**Telas/fluxos relacionados:** Painel do monitor --- lista de inscritos

**4. Palestrante**

Perfil não descrito no documento de Visão e Escopo original. Sugestão de
escopo mínimo: acesso informativo ao evento em que participa como
palestrante, com tratamento de presença/certificação similar ao de um
participante.

**US23 --- Consultar informações do evento em que vou palestrar**

Como palestrante, quero consultar data, horário, local e programação do
evento em que fui designado para me preparar adequadamente.

**Critérios de aceitação:**

-   Fluxo principal: ao acessar sua área, o palestrante visualiza os
    eventos/subeventos em que foi designado, com todos os dados
    operacionais.

-   Alternativo: se o evento tiver múltiplas sessões, o palestrante
    visualiza especificamente o horário da sua sessão.

-   Erro/impedimento: se não houver eventos atribuídos, a tela informa
    isso claramente.

-   Regra de negócio: palestrante só visualiza eventos nos quais foi
    designado (ver US11).

-   Permissão: acesso restrito ao próprio palestrante.

**Prioridade:** Should

**Telas/fluxos relacionados:** Área do palestrante

**US24 --- Anexar material de apoio à palestra**

Como palestrante, quero anexar slides ou material de apoio ao evento
para que fiquem disponíveis à organização e, quando aplicável, aos
participantes.

**Critérios de aceitação:**

-   Fluxo principal: o palestrante anexa um arquivo ao evento/subevento
    em que está designado.

-   Alternativo: o material anexado pode ser marcado como público
    (visível a participantes) ou restrito (apenas à organização).

-   Erro/impedimento: tipos de arquivo não suportados ou tamanho
    excessivo são rejeitados com mensagem clara.

-   Regra de negócio: apenas o palestrante designado ao evento pode
    anexar material àquela sessão.

-   Permissão: restrita ao palestrante designado.

**Prioridade:** Could

**Telas/fluxos relacionados:** Área do palestrante --- materiais

**US25 --- Receber certificado de participação como palestrante**

Como palestrante, quero receber um certificado de participação como
palestrante para comprovar minha atuação no evento.

**Critérios de aceitação:**

-   Fluxo principal: após a realização do evento e confirmação de
    presença do palestrante, o certificado é emitido com a função
    \"palestrante\" identificada.

-   Alternativo: o certificado segue o mesmo modelo de verificação por
    código único usado para participantes (RN10).

-   Erro/impedimento: sem confirmação de presença, o certificado não é
    emitido (RN09).

-   Regra de negócio: o certificado de palestrante deve diferenciar essa
    função da de participante comum.

-   Permissão: apenas o próprio palestrante acessa seu certificado.

**Prioridade:** Could

**Telas/fluxos relacionados:** Área do palestrante --- certificado

**5. Mestre de Cerimônia**

Visão consolidada da programação do evento para conduzir a sessão.

**US26 --- Consultar roteiro/programação do evento**

Como mestre de cerimônia, quero consultar o roteiro completo do evento,
incluindo subeventos, horários e palestrantes, para conduzir a cerimônia
com segurança.

**Critérios de aceitação:**

-   Fluxo principal: o mestre de cerimônia visualiza a sequência de
    subeventos/sessões do evento em que foi designado, com horários e
    responsáveis por cada sessão.

-   Alternativo: é possível visualizar dados de contato ou observações
    registradas pelo organizador sobre cada sessão.

-   Erro/impedimento: se o evento não tiver subeventos cadastrados, a
    tela informa que a programação detalhada ainda não foi definida.

-   Regra de negócio: mestre de cerimônia só acessa a programação de
    eventos nos quais foi designado.

-   Permissão: acesso restrito ao mestre de cerimônia designado.

**Prioridade:** Could

**Telas/fluxos relacionados:** Área do mestre de cerimônia --- roteiro
do evento

**US27 --- Registrar início/encerramento de cada sessão**

Como mestre de cerimônia, quero marcar o início e o encerramento de cada
sessão/subevento durante o evento para manter o andamento da programação
registrado no sistema.

**Critérios de aceitação:**

-   Fluxo principal: ao marcar \"iniciar sessão\", o horário real de
    início é registrado; ao marcar \"encerrar sessão\", o horário real
    de término é registrado.

-   Alternativo: caso uma sessão atrase, o sistema mantém o horário
    planejado e o horário real lado a lado, sem bloquear o fluxo.

-   Erro/impedimento: não é possível encerrar uma sessão que não foi
    iniciada.

-   Regra de negócio: os registros de horário real ficam disponíveis ao
    organizador para acompanhamento e para o dashboard (US09).

-   Permissão: restrita ao mestre de cerimônia designado para o evento.

**Prioridade:** Could

**Telas/fluxos relacionados:** Área do mestre de cerimônia --- controle
da sessão
