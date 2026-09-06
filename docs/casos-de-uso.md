# Casos de Uso — Projeto Auditório Inteligente

**Baseado em:** Visão e Escopo do Projeto, User Stories e Modelo de Domínio já elaborados.
**Referência metodológica:** Valente, M. T. — *Engenharia de Software Moderna*, Cap. 3, Seção 3.4 — Casos de Uso ([engsoftmoderna.info/cap3.html#casos-de-uso](https://engsoftmoderna.info/cap3.html#casos-de-uso)).

---

## 1. Lembrete rápido

Seguindo a recomendação do capítulo, evitamos aqui casos de uso puramente CRUD (nesses casos, um único caso de uso "Gerenciar X" resume as operações) e mantivemos os fluxos normais enxutos (idealmente até 9 passos), movendo decisões para as extensões.

Quando um caso de uso **inclui** outro, o nome do caso de uso incluído aparece em **negrito** (substituindo o sublinhado usado no livro, por limitação do Markdown).

---

## 2. Índice: atores x casos de uso

| Caso de uso | Ator principal | Ator(es) secundário(s) |
|---|---|---|
| UC01 — Gerenciar Locais | Administrador/Organizador | — |
| UC02 — Consultar Disponibilidade de Locais | Administrador/Organizador | — |
| UC03 — Criar Evento | Administrador/Organizador | — |
| UC04 — Editar Evento | Administrador/Organizador | — |
| UC05 — Encerrar Evento | Administrador/Organizador | — |
| UC06 — Ajustar Vagas do Evento | Administrador/Organizador | Participante (impactado pela fila) |
| UC07 — Designar Equipe do Evento | Administrador/Organizador | Palestrante, Mestre de Cerimônia, Monitor/Voluntário |
| UC08 — Consultar Catálogo de Eventos | Participante | — |
| UC09 — Inscrever-se em Evento | Participante | — |
| UC10 — Cancelar Inscrição | Participante | — |
| UC11 — Validar Check-in | Administrador/Organizador ou Monitor/Voluntário | Participante |
| UC12 — Consultar Certificados | Participante | — |
| UC13 — Conferir Validade de Certificado | Administrador/Organizador | — |
| UC14 — Consultar Pontuação de AC/APO | Participante | — |
| UC15 — Anexar Material de Apoio | Palestrante | Administrador/Organizador |
| UC16 — Conduzir Programação do Evento | Mestre de Cerimônia | — |
| UC17 — Acompanhar Painel do Evento | Administrador/Organizador | — |

---

## 3. Casos de uso — Administrador/Organizador

### UC01 — Gerenciar Locais
**Ator principal:** Administrador/Organizador

Este é um caso de uso essencialmente CRUD, por isso é descrito em texto corrido em vez de passos numerados: o administrador pode cadastrar um novo local informando nome, capacidade e localização; consultar a lista de locais já cadastrados; alterar os dados de um local existente; e desativar um local que não deve mais ser usado em novos eventos. Locais desativados permanecem no histórico de eventos já realizados, mas não podem ser selecionados na criação de novos eventos.

**US relacionadas:** US01

---

### UC02 — Consultar Disponibilidade de Locais
**Ator principal:** Administrador/Organizador
**Pré-condição:** existe ao menos um local cadastrado.

**Fluxo normal:**
1. Administrador informa a data e o intervalo de horário desejado.
2. Administrador informa a capacidade mínima necessária para o evento.
3. Sistema lista os locais livres naquele horário e com capacidade compatível.
4. Administrador seleciona um dos locais retornados.

**Extensões:**
- 2a - Administrador não informa capacidade mínima: sistema lista todos os locais livres no horário, independentemente da capacidade.
- 3a - Nenhum local atende aos critérios informados: sistema informa que não há local disponível e sugere ajustar data, horário ou capacidade.

**Casos de uso relacionados:** incluído por **UC03 — Criar Evento**.
**US relacionadas:** US02

---

### UC03 — Criar Evento
**Ator principal:** Administrador/Organizador
**Pré-condição:** existe ao menos um local cadastrado e disponível.
**Pós-condição:** o evento passa a existir com status "aberto" e aparece no Catálogo de Eventos.

**Fluxo normal:**
1. Administrador informa título, descrição, data, horário de início e término do evento.
2. Administrador realiza **Consultar Disponibilidade de Locais**.
3. Administrador seleciona o local para o evento.
4. Administrador informa o número de vagas do evento.
5. Administrador confirma a criação do evento.
6. Sistema registra o evento com status "aberto".

**Extensões:**
- 1a - Evento não terá local físico (evento digital): administrador informa a plataforma eletrônica utilizada em vez de um local; passo 2 e 3 são pulados.
- 4a - Evento digital sem limite de vagas: administrador marca o evento como "sem limite de vagas".
- 5a - Dados obrigatórios ausentes (título, data, horário ou vagas): sistema aponta os campos pendentes e impede a confirmação.
- 6a - Local já possui outro evento no mesmo horário: sistema rejeita a criação e solicita novo horário ou local.

**Casos de uso relacionados:** inclui **UC02 — Consultar Disponibilidade de Locais**.
**US relacionadas:** US03

---

### UC04 — Editar Evento
**Ator principal:** Administrador/Organizador
**Pré-condição:** o evento existe e não está encerrado.

**Fluxo normal:**
1. Administrador seleciona o evento a ser editado.
2. Administrador altera os dados desejados (título, descrição, data, horário ou local).
3. Sistema salva as alterações e atualiza o evento no Catálogo de Eventos.

**Extensões:**
- 2a - Alteração de local ou horário gera conflito com outro evento: sistema rejeita a alteração e informa o conflito.
- 2b - Evento já possui inscrições confirmadas e a alteração impacta significativamente data/horário: sistema alerta o administrador sobre o impacto antes de confirmar.

**Casos de uso relacionados:** relacionado a **UC05 — Encerrar Evento** e **UC06 — Ajustar Vagas do Evento**.
**US relacionadas:** US04

---

### UC05 — Encerrar Evento
**Ator principal:** Administrador/Organizador
**Pré-condição:** o evento existe.
**Pós-condição:** o evento não aceita mais inscrições, mas permanece disponível para consulta histórica.

**Fluxo normal:**
1. Administrador seleciona o evento a ser encerrado.
2. Administrador confirma o encerramento.
3. Sistema altera o status do evento para "encerrado".

**Extensões:**
- 2a - Evento possui participantes em fila de espera no momento do encerramento: sistema notifica que a fila será descartada e pede confirmação adicional.

**US relacionadas:** US04

---

### UC06 — Ajustar Vagas do Evento
**Ator principal:** Administrador/Organizador
**Ator secundário:** Participante (pode ser impactado pela promoção da fila de espera)
**Pré-condição:** o evento existe e está aberto.

**Fluxo normal:**
1. Administrador seleciona o evento.
2. Administrador informa o novo número de vagas.
3. Sistema atualiza o total de vagas do evento.

**Extensões:**
- 2a - Novo número de vagas é menor que o total de inscrições já confirmadas: sistema rejeita a alteração e informa o número mínimo permitido.
- 3a - Novo número de vagas é maior que o anterior e existem participantes em fila de espera: sistema promove automaticamente, em ordem de entrada, os participantes elegíveis da fila até preencher as novas vagas ou esgotar a fila.

**US relacionadas:** US05

---

### UC07 — Designar Equipe do Evento
**Ator principal:** Administrador/Organizador
**Atores secundários:** Palestrante, Mestre de Cerimônia, Monitor/Voluntário
**Pré-condição:** o evento existe.

**Fluxo normal:**
1. Administrador seleciona o evento.
2. Administrador busca uma pessoa cadastrada no sistema.
3. Administrador atribui a essa pessoa um papel no evento (Palestrante, Mestre de Cerimônia ou Monitor/Voluntário).
4. Sistema associa a pessoa ao evento com o papel escolhido, concedendo as permissões correspondentes apenas para aquele evento.

**Extensões:**
- 2a - Pessoa buscada não está cadastrada no sistema: administrador é orientado a realizar o cadastro da pessoa antes de designá-la.
- 3a - Papel escolhido é Palestrante em um evento com múltiplos subeventos: administrador especifica a qual subevento (sessão) o palestrante está vinculado.

**US relacionadas:** US11 *(extensão do escopo original — a confirmar com stakeholders)*

---

### UC17 — Acompanhar Painel do Evento
**Ator principal:** Administrador/Organizador
**Pré-condição:** o evento existe.

**Fluxo normal:**
1. Administrador seleciona o evento.
2. Sistema exibe contagens consolidadas: vagas totais, inscritos confirmados, participantes em fila de espera, presenças registradas e certificados emitidos.
3. Administrador filtra as informações por status de inscrição, quando necessário.

**Extensões:**
- 2a - Evento ainda não possui nenhuma inscrição: sistema exibe uma mensagem informativa, em vez de contagens zeradas sem contexto.

**US relacionadas:** US09

---

## 4. Casos de uso — Participante

### UC08 — Consultar Catálogo de Eventos
**Ator principal:** Participante

**Fluxo normal:**
1. Participante acessa o catálogo de eventos disponíveis.
2. Sistema exibe os eventos abertos, com data, horário, local e situação das vagas.
3. Participante seleciona um evento para ver mais detalhes.
4. Sistema exibe os detalhes do evento, incluindo seus subeventos, quando existirem.

**Extensões:**
- 2a - Não há eventos abertos no momento: sistema informa essa condição de forma explícita.

**Casos de uso relacionados:** incluído por **UC09 — Inscrever-se em Evento**.
**US relacionadas:** US12

---

### UC09 — Inscrever-se em Evento
**Ator principal:** Participante
**Pós-condição:** a inscrição do participante passa a existir com status "confirmada" ou "em fila de espera".

**Fluxo normal:**
1. Participante realiza **Consultar Catálogo de Eventos** até encontrar o evento desejado.
2. Participante solicita inscrição no evento.
3. Sistema verifica se há vaga disponível.
4. Sistema confirma a inscrição do participante.
5. Sistema disponibiliza o evento na área pessoal do participante.

**Extensões:**
- 3a - Não há vagas disponíveis e o evento permite fila de espera: sistema inclui o participante na fila, preservando a ordem de entrada, e informa sua posição.
- 3b - Não há vagas disponíveis e o evento não permite fila de espera: sistema informa que o evento está lotado, sem oferecer alternativa.
- 4a - Participante já possui inscrição ativa no mesmo evento: sistema rejeita a nova inscrição e informa o motivo.
- 4b - Evento já está encerrado, fechado ou já foi realizado: sistema rejeita a inscrição.

**Casos de uso relacionados:** inclui **UC08 — Consultar Catálogo de Eventos**.
**US relacionadas:** US13, US15

---

### UC10 — Cancelar Inscrição
**Ator principal:** Participante
**Pré-condição:** o participante possui uma inscrição confirmada ou em fila de espera.
**Pós-condição:** a vaga é liberada; se houver fila de espera, o próximo participante elegível é promovido.

**Fluxo normal:**
1. Participante acessa suas inscrições.
2. Participante seleciona a inscrição a ser cancelada.
3. Participante confirma o cancelamento.
4. Sistema altera o status da inscrição para "cancelada" e libera a vaga.

**Extensões:**
- 4a - Existem participantes em fila de espera para o evento: sistema promove automaticamente o primeiro participante elegível da fila.
- 2a - Inscrição já está com status "concluído" (evento já realizado, com presença registrada): sistema não permite o cancelamento.

**US relacionadas:** US14

---

### UC11 — Validar Check-in
**Ator principal:** Administrador/Organizador ou Monitor/Voluntário
**Ator secundário:** Participante (apresenta seu identificador)
**Pré-condição:** o participante possui inscrição confirmada no evento.
**Pós-condição:** a presença do participante é registrada com data e horário; um certificado passa a poder ser emitido.

**Fluxo normal:**
1. Participante apresenta seu identificador de check-in (QR Code ou chip do crachá).
2. Administrador ou Monitor lê o identificador apresentado.
3. Sistema localiza a inscrição correspondente ao identificador.
4. Sistema registra a presença do participante, com o horário do check-in.
5. Sistema informa que o check-in foi aceito.

**Extensões:**
- 3a - Identificador não corresponde a nenhuma inscrição confirmada no evento: sistema rejeita o check-in e informa o motivo.
- 3b - Identificador já foi utilizado anteriormente para check-in neste evento: sistema rejeita a nova tentativa, informando que a presença já havia sido registrada.
- 4a - Ator que realiza a leitura é um Monitor/Voluntário: sistema só aceita a validação se o Monitor estiver designado a esse evento específico (ver **UC07 — Designar Equipe do Evento**).
- 5a - Presença registrada com sucesso: certificado é disponibilizado ao participante (ver **UC12 — Consultar Certificados**).

**Casos de uso relacionados:** habilita **UC12 — Consultar Certificados**; depende de **UC07 — Designar Equipe do Evento**, quando o ator é Monitor.
**US relacionadas:** US07, US17, US21

---

### UC12 — Consultar Certificados
**Ator principal:** Participante
**Pré-condição:** o participante teve presença registrada em ao menos um evento.

**Fluxo normal:**
1. Participante acessa sua área de certificados.
2. Sistema lista os certificados disponíveis, um por evento com presença registrada.
3. Participante seleciona um certificado.
4. Sistema exibe o certificado com nome, evento, data, carga horária e código de verificação.

**Extensões:**
- 2a - Participante não possui certificados disponíveis: sistema exibe uma mensagem informativa.

**US relacionadas:** US18

---

### UC13 — Conferir Validade de Certificado
**Ator principal:** Administrador/Organizador

**Fluxo normal:**
1. Administrador informa o código de verificação de um certificado.
2. Sistema localiza o certificado correspondente ao código.
3. Sistema exibe os dados do certificado (participante, evento, data, carga horária).

**Extensões:**
- 2a - Código informado não corresponde a nenhum certificado emitido: sistema informa que o código é inválido.

**US relacionadas:** US08

---

### UC14 — Consultar Pontuação de Atividades Complementares / APO
**Ator principal:** Participante

**Fluxo normal:**
1. Participante acessa a área de pontuação de atividades complementares (ou APO, para Stricto Sensu).
2. Sistema soma a carga horária de todos os certificados obtidos pelo participante.
3. Sistema exibe a pontuação total, categorizada por tipo de atividade.

**Extensões:**
- 2a - Participante não possui certificados: sistema exibe pontuação zerada, com explicação.

**US relacionadas:** US19

---

## 5. Casos de uso — Palestrante

### UC15 — Anexar Material de Apoio
**Ator principal:** Palestrante
**Ator secundário:** Administrador/Organizador (pode remover material inadequado)
**Pré-condição:** o palestrante está designado a um evento ou subevento (ver **UC07 — Designar Equipe do Evento**).

**Fluxo normal:**
1. Palestrante acessa o evento/subevento em que está designado.
2. Palestrante seleciona o arquivo de material de apoio a ser anexado.
3. Palestrante define se o material é público (visível a participantes) ou restrito à organização.
4. Sistema anexa o material ao evento/subevento.

**Extensões:**
- 2a - Tipo de arquivo não suportado ou tamanho excede o limite permitido: sistema rejeita o envio e informa a restrição.
- 1a - Palestrante não está designado a nenhum evento: sistema informa que não há eventos disponíveis para anexar material.

**US relacionadas:** US23, US24 *(extensão do escopo original — a confirmar com stakeholders)*

---

## 6. Casos de uso — Mestre de Cerimônia

### UC16 — Conduzir Programação do Evento
**Ator principal:** Mestre de Cerimônia
**Pré-condição:** o Mestre de Cerimônia está designado ao evento (ver **UC07 — Designar Equipe do Evento**).

**Fluxo normal:**
1. Mestre de Cerimônia acessa o roteiro do evento, com a lista de subeventos, horários e palestrantes.
2. Mestre de Cerimônia marca o início de um subevento.
3. Sistema registra o horário real de início do subevento.
4. Mestre de Cerimônia marca o encerramento do subevento.
5. Sistema registra o horário real de término do subevento.
6. Mestre de Cerimônia repete os passos 2 a 5 para o próximo subevento da programação.

**Extensões:**
- 1a - Evento não possui subeventos cadastrados: sistema informa que a programação detalhada ainda não foi definida.
- 4a - Mestre de Cerimônia tenta encerrar um subevento que não foi iniciado: sistema rejeita a ação e solicita que o subevento seja iniciado antes.

**US relacionadas:** US26, US27 *(extensão do escopo original — a confirmar com stakeholders)*

---

## 7. Rastreabilidade com o escopo original

| Caso de uso | Requisito funcional da Visão e Escopo |
|---|---|
| UC01, UC02 | F02, F03 |
| UC03, UC04, UC05, UC06 | F04 |
| UC08 | F05 |
| UC09, UC10 | F06, F07, F08 |
| UC11 | F09 |
| UC12, UC13 | F10 |
| UC17 | F11 |
| UC07, UC14, UC15, UC16 | Extensões de escopo propostas pelo grupo (não descritas na Visão e Escopo original) |

---

## 8. Observações finais

- Vocabulário padronizado com o **Glossário** do Modelo de Domínio (`docs/modelo-dominio.md`) — os mesmos termos (Local, Evento, Subevento, Inscrição, Check-in, Certificado, Pontuação AC/APO) são usados em ambos os documentos, evitando o problema apontado no capítulo de referência: *"é muito difícil ser bem sucedido em um projeto no qual os usuários e desenvolvedores referem-se às mesmas coisas usando nomes diferentes"*.
- Assim como no Modelo de Domínio e nas User Stories, os casos de uso que envolvem **Palestrante**, **Mestre de Cerimônia** e **Monitor/Voluntário** são extensões propostas pelo grupo e ainda dependem de validação dos stakeholders.
- Optou-se por **não** produzir um Diagrama UML de Casos de Uso, seguindo a recomendação citada no capítulo de referência (Larman e Fowler) de que o valor está no texto dos casos de uso, e não em um diagrama gráfico — a tabela da Seção 2 cumpre o papel de índice.
