# Modelo de Domínio — Sistema de Gestão de Eventos e Auditórios

**Projeto:** Auditório Inteligente
**Baseado em:** Visão e Escopo do Projeto + User Stories (Administrador/Organizador, Participante, Ajudante/Monitor/Voluntário, Palestrante, Mestre de Cerimônia)
**Metodologia de referência:** Larman, C. — *Applying UML and Patterns* (Modelo de Domínio, UP)

> **Nota de revisão — Sprint 2:** durante o detalhamento da arquitetura (ver `docs/arquitetura.md`), o grupo e o professor refinaram a regra de que **o local pertence ao Subevento (Sessão), não ao Evento**. Um Evento (ex.: "Semana da FCI") é um contêiner que pode ter várias Sessões em locais diferentes; quem de fato ocupa um Local/Espaço, com data e horário próprios, é a Sessão. As seções 4 e 5 abaixo já refletem essa correção. Ficou pendente para um sprint futuro a formalização de **Espaço** com sua hierarquia Campus → Prédio (ver `docs/arquitetura.md`), que na intensão do conceito **Local** aqui já era prevista, mas agora é cadastrável.

> **Nota de revisão — Sprint 3 (inscrições):**
> 1. **A Inscrição passa a ser feita no Subevento (Sessão), não no Evento.** É a sessão que tem horário, local e vagas próprios; um aluno pode querer só a palestra de abertura e não a oficina do dia seguinte. A associação "recebe" foi movida de Evento para Subevento.
> 2. **Fila de espera confirmada como estado da Inscrição** (status "em espera" + ordem de chegada), sem classe própria — era o ponto em aberto 2 da seção 7.
> 3. **Novo conceito: Notificação** — o aviso que a pessoa recebe quando é promovida da fila, quando a organização cancela a inscrição dela ou quando um evento é cancelado.
> 4. **Monitor/Voluntário registra "extra"** — na porta do evento, quando sobra vaga depois que a sessão começou, o Monitor (no sistema, papel **Assistente**) inscreve quem chegou, mesmo sem conta (só nome e e-mail).
> 5. A **conta de acesso** (e-mail, senha, login Microsoft) é detalhe de software e fica no diagrama de classes (`docs/diagrama-de-classes.md`), não aqui.

---

## 1. O que é (e o que não é) este documento

Conforme a disciplina de Modelagem de Domínio (Larman), este documento **não** descreve classes de software, interfaces, telas ou componentes do protótipo. Ele é uma **representação visual de classes conceituais** — ideias e coisas do domínio de eventos acadêmicos da FCI — usando notação UML, **sem operações**.

O objetivo é mostrar:
- os objetos/conceitos do domínio;
- as associações entre esses conceitos;
- os atributos de cada conceito.

Um conceito aqui é entendido pelos seus três aspectos clássicos: **símbolo** (o nome), **intenção** (a definição) e **extensão** (o conjunto de instâncias a que ele se aplica). Ex.: o conceito **Inscrição** tem como intenção "o vínculo formal entre um participante e um subevento, com um status de confirmação" e como extensão o conjunto de todas as inscrições já realizadas no sistema.

---

## 2. Estratégia de identificação das classes conceituais

Duas técnicas foram combinadas, como recomendado:

1. **Lista de categorias de Larman** — usada para não deixar passar conceitos de tipos diferentes (papéis de pessoas, transações, lugares, organizações, registros, catálogos etc.).
2. **Identificação de frases nominais** — extraídas do enunciado dos stakeholders (transcrição do Prof. Fábio) e das User Stories já elaboradas (ex.: "auditório", "vaga", "fila de espera", "certificado", "check-in", "atividade complementar/APO").

### 2.1 Mapeamento por categoria (Larman)

| Categoria (Larman) | Conceitos candidatos no domínio |
|---|---|
| 1. Objetos físicos/tangíveis | Local (Auditório), Crachá |
| 3. Lugares | Local (Auditório) |
| 4. Transações | Inscrição, Check-in, Emissão de Certificado |
| 5. Itens de linha de transação | Subevento (sessão dentro de um Evento) |
| 6. Papéis de pessoas | Administrador/Organizador, Participante, Monitor/Voluntário, Palestrante, Mestre de Cerimônia |
| 7. Contêineres de outras coisas | Evento (contém Subeventos) |
| 9. Sistemas externos ao sistema | Leitor de Crachá (chip), Plataforma de Videoconferência (Teams) |
| 11. Organizações | FCI, Coordenação de Extensão, IAM, Laboratório de Pesquisa |
| 12. Eventos | Evento, Subevento, Check-in |
| 15. Catálogos | Catálogo de Eventos |
| 16. Registros financeiros/contratuais | Certificado, Pontuação de Atividade Complementar/APO |
| 18. Manuais, documentos | Certificado (documento), Material de Apoio |

> **Nota:** os papéis de pessoa (categoria 6) foram modelados como especializações do conceito **Pessoa**, já que a mesma pessoa pode assumir mais de um papel em eventos diferentes (ex.: um aluno monitor em um evento pode ser participante em outro).

---

## 3. Classes conceituais e definições (intensão)

| Classe conceitual | Definição (intensão) |
|---|---|
| **Pessoa** | Um indivíduo cadastrado no sistema, que pode assumir um ou mais papéis conforme o evento. |
| **Administrador/Organizador** | Papel de pessoa responsável por cadastrar locais, criar e gerenciar eventos, validar presença e acompanhar certificação. |
| **Participante** | Papel de pessoa (aluno de graduação, EaD, lato, stricto, ou convidado) que se inscreve e comparece a eventos. |
| **Monitor/Voluntário** | Papel de pessoa designado para apoiar operacionalmente um evento específico, incluindo o credenciamento. |
| **Palestrante** | Papel de pessoa designado para conduzir uma palestra ou sessão dentro de um evento. |
| **Mestre de Cerimônia** | Papel de pessoa responsável por conduzir a programação de um evento. |
| **Organização** | Entidade institucional que promove eventos (ex.: FCI, Coordenação de Extensão, IAM, Laboratório de Pesquisa). |
| **Local** | Espaço (auditório, sala, ou plataforma online) com capacidade definida (quando físico), onde uma sessão específica ocorre. Ver nota de revisão no topo do documento — na arquitetura (Sprint 2) evoluiu para o conceito **Espaço**, com hierarquia Campus → Prédio. |
| **Evento** | Um contêiner de programação acadêmica (ex.: "Semana da FCI") com título, período (data de início e fim) e status, que agrupa um ou mais Subeventos. Não tem local próprio. |
| **Subevento** | Uma sessão, palestra, oficina ou atividade específica contida dentro de um Evento maior (ex.: uma palestra dentro da Semana da Tecnologia), com data/horário de início e fim próprios, local, palestrante/monitor responsável e vagas. |
| **Catálogo de Eventos** | A relação de eventos e subeventos ainda abertos para inscrição, consultável e filtrável pelos participantes. |
| **Inscrição** | O vínculo formal entre um Participante e um **Subevento**, com um status (confirmada, em fila de espera, cancelada) e a data de entrada — que define a ordem da fila de espera. Pode ser marcada como **extra** quando registrada por um Monitor na porta, após o início do subevento. |
| **Notificação** | Aviso dirigido a uma Pessoa sobre algo que mudou na sua inscrição (vaga liberada pela fila, cancelamento pela organização, evento cancelado). Também é enviado por e-mail. |
| **Identificador de Check-in** | O código (QR Code) ou meio físico (chip do crachá) usado para validar a presença de um participante. |
| **Check-in** | O registro do comparecimento efetivo de uma pessoa a um evento, associado a um horário. |
| **Certificado** | O documento emitido a quem teve presença registrada, contendo um código único de verificação. |
| **Pontuação de Atividade Complementar / APO** | O registro acumulado de carga horária/pontuação de um participante, com base nos certificados obtidos. |
| **Material de Apoio** | Arquivo (ex.: slides) anexado a um evento ou subevento por um palestrante. |

---

## 4. Diagrama do Modelo de Domínio

> Diagrama em notação UML (Mermaid `classDiagram`), sem operações — apenas conceitos, atributos e associações, conforme recomendado para um Modelo de Domínio.

```mermaid
classDiagram
    class Pessoa {
      +nome
      +documento
      +email
    }

    class Administrador {
    }
    class Participante {
      +tipoDeVinculo
    }
    class Monitor {
    }
    class Palestrante {
    }
    class MestreDeCerimonia {
    }

    Pessoa <|-- Administrador
    Pessoa <|-- Participante
    Pessoa <|-- Monitor
    Pessoa <|-- Palestrante
    Pessoa <|-- MestreDeCerimonia

    class Organizacao {
      +nome
      +tipo
    }

    class Local {
      +nome
      +capacidade
      +localizacao
    }

    class Evento {
      +titulo
      +descricao
      +dataInicio
      +dataFim
      +status
    }

    class Subevento {
      +titulo
      +tipo
      +dataInicio
      +horaInicio
      +dataFim
      +horaFim
      +vagas
    }

    class CatalogoDeEventos {
    }

    class Inscricao {
      +dataHora
      +status
      +extra
    }

    class Notificacao {
      +titulo
      +mensagem
      +dataHora
      +lida
    }

    class IdentificadorDeCheckIn {
      +codigo
      +tipo
    }

    class CheckIn {
      +dataHora
      +statusValidacao
    }

    class Certificado {
      +codigoVerificacao
      +cargaHoraria
      +dataEmissao
      +papelDoTitular
    }

    class PontuacaoAC_APO {
      +tipo
      +cargaHorariaAcumulada
    }

    class MaterialDeApoio {
      +nomeArquivo
      +visibilidade
    }

    Subevento "0..*" -- "1" Local : ocorre-em
    Evento "0..*" -- "0..1" Organizacao : promovido-por
    Evento "1" -- "0..*" Subevento : possui
    Evento "1" -- "0..1" Administrador : criado-por
    Evento "0..*" -- "0..*" Monitor : apoiado-por
    Evento "0..1" -- "0..1" MestreDeCerimonia : conduzido-por
    Subevento "0..*" -- "1" Palestrante : ministrado-por
    Subevento "0..*" -- "0..*" MaterialDeApoio : possui

    CatalogoDeEventos "1" -- "0..*" Evento : lista

    Participante "1" -- "0..*" Inscricao : realiza
    Subevento "1" -- "0..*" Inscricao : recebe
    Monitor "0..1" -- "0..*" Inscricao : registra-extra
    Pessoa "1" -- "0..*" Notificacao : recebe-aviso

    Inscricao "1" -- "0..1" CheckIn : confirmada-por
    CheckIn "1" -- "1" IdentificadorDeCheckIn : valida

    CheckIn "1" -- "0..1" Certificado : habilita-emissao-de
    Certificado "0..*" -- "1" Participante : emitido-para
    Certificado "0..*" -- "1" Evento : refere-se-a

    Participante "1" -- "0..1" PontuacaoAC_APO : acumula
    Certificado "0..*" -- "0..1" PontuacaoAC_APO : contribui-para
```

---

## 5. Tabela de associações

| Associação | Classe A | Multiplicidade A | Classe B | Multiplicidade B |
|---|---|---|---|---|
| ocorre-em | Subevento | 0..* | Local | 1 |
| promovido-por | Evento | 0..* | Organização | 0..1 |
| possui | Evento | 1 | Subevento | 0..* |
| criado-por | Evento | 1 | Administrador | 0..1 |
| apoiado-por | Evento | 0..* | Monitor | 0..* |
| conduzido-por | Evento | 0..1 | Mestre de Cerimônia | 0..1 |
| ministrado-por | Subevento | 0..* | Palestrante | 1 |
| possui (material) | Subevento | 0..* | Material de Apoio | 0..* |
| lista | Catálogo de Eventos | 1 | Evento | 0..* |
| realiza | Participante | 1 | Inscrição | 0..* |
| recebe | Subevento | 1 | Inscrição | 0..* |
| registra-extra | Monitor | 0..1 | Inscrição | 0..* |
| recebe-aviso | Pessoa | 1 | Notificação | 0..* |
| confirmada-por | Inscrição | 1 | Check-in | 0..1 |
| valida | Check-in | 1 | Identificador de Check-in | 1 |
| habilita-emissão-de | Check-in | 1 | Certificado | 0..1 |
| emitido-para | Certificado | 0..* | Participante | 1 |
| refere-se-a | Certificado | 0..* | Evento | 1 |
| acumula | Participante | 1 | Pontuação AC/APO | 0..1 |
| contribui-para | Certificado | 0..* | Pontuação AC/APO | 0..1 |

> As multiplicidades seguem as regras de negócio já definidas na Visão e Escopo (ex.: RN03 — número de inscrições confirmadas não ultrapassa as vagas do subevento; RN05 — a fila de espera anda por ordem de chegada; RN06 — uma pessoa tem no máximo uma inscrição ativa por subevento; uma pessoa também não pode ter inscrição ativa em dois subeventos que acontecem no mesmo horário; RN09 — só há certificado quando há presença registrada).

---

## 6. Decisões de modelagem (aplicando as heurísticas do Larman)

- **"Store deveria ser atributo ou classe conceitual separada?"** — Aplicado a **Local**: como um auditório tem identidade própria, é referenciado em vários subeventos e tem atributos (capacidade, localização) que não fazem sentido como um simples texto, ele foi modelado como classe conceitual separada, não como atributo de Evento ou Subevento.
- **Local pertence ao Subevento, não ao Evento** (revisado no Sprint 2) — Um Evento pode reunir Subeventos em locais diferentes (ex.: a Semana da FCI tem palestras em auditórios distintos e oficinas 100% online); por isso quem de fato "ocorre-em" um Local é o Subevento, e o Evento é apenas o contêiner de programação.
- **"Na dúvida, faça-o um conceito separado"** — Isso levou a modelar **Organização**, **Identificador de Check-in** e **Pontuação AC/APO** como classes próprias, em vez de atributos soltos em Evento, Check-in e Participante, respectivamente.
- **Papéis de pessoa (Party-Role)** — Como a mesma pessoa pode ser Participante em um evento e Monitor em outro, os papéis foram modelados como especializações de **Pessoa**, evitando duplicar cadastro de dados pessoais.
- **Subevento como "item de linha"** — Por analogia com `Sale`→`SalesLineItem` do exemplo clássico, `Evento`→`Subevento` foi modelado da mesma forma: o Subevento só existe no contexto de um Evento.
- **Inscrição no Subevento** (revisado no Sprint 3) — pelo mesmo raciocínio do Local: vagas e horário são do Subevento, então é nele que a pessoa reserva o lugar. As inscrições "de um evento" passam a ser a união das inscrições dos seus subeventos.
- **Fila de espera como estado, não como classe** (confirmado no Sprint 3) — a ordem da fila é a data de entrada da Inscrição. Uma classe `FilaDeEspera` não teria atributos próprios além dessa ordem.
- **Sem operações** — Nenhuma classe deste diagrama contém métodos; comportamento do sistema (ex.: "validar check-in", "promover fila de espera") pertence ao Modelo de Design, não ao Modelo de Domínio.

---

## 7. Pontos em aberto / a validar com os stakeholders

Estes pontos foram sinalizados também nas User Stories e no roteiro de validação em vídeo, e reaparecem aqui como decisões de modelagem que dependem de confirmação:

1. **Monitor, Palestrante e Mestre de Cerimônia** como papéis formais de pessoa no sistema — ainda não confirmados pelos stakeholders como parte do escopo oficial. Na implementação do Sprint 2, Palestrante e Monitor entraram como campos de texto livre na Sessão (decisão temporária). No Sprint 3, o Monitor ganhou um papel de acesso (**Assistente**) para registrar extras na porta, mas ainda não é vinculado a sessões específicas.
2. **Fila de espera** — resolvido no Sprint 3: fica como estado da `Inscrição`, ordenada pela data de entrada (ver seção 6).
3. **Pontuação AC/APO** foi modelada como um "saldo acumulado" simples; o cálculo exato de pontuação por tipo de atividade ainda depende de confirmação da coordenação.
4. **Local → Espaço** — o conceito de Local evoluiu, na arquitetura do Sprint 2, para **Espaço**, com hierarquia cadastrável Campus → Prédio → Espaço, e um tipo (Online / Físico / Híbrido). O atributo `vagas` também migrou de Evento para Subevento (Sessão), já refletido nas seções 4 e 5 deste documento.
5. **"Já participei"** — enquanto o Check-in não existe, a área "Minhas inscrições" considera "participou" quem estava confirmado e o subevento terminou. Quando o Check-in for implementado, passa a exigir presença registrada (associação `confirmada-por`).

---

## 8. Glossário (síntese)

| Termo | Significado |
|---|---|
| AC | Atividade Complementar (graduação) |
| APO | Atividade Prática/Pontuada equivalente à AC, para alunos de Stricto Sensu |
| Check-in | Ato de validar a presença de uma pessoa em um evento |
| WTT / STI | Eventos principais da FCI (Workshop de Tecnologia / Semana da Tecnologia e Inovação) |
| FCI | Faculdade de Computação e Informática |
| IAM | Centro Mackenzie de Inteligência Artificial |

---

**Referência bibliográfica:**
Larman, C. (2002) *Applying UML and Patterns — An Introduction to Object-Oriented Analysis and Design and the Unified Process*, Prentice-Hall.
