# Plano: presença nas sessões e certificados

Branch: `athia2` · Situação em 22/11/2026

Este documento levanta como o sistema está hoje e o que falta para:

1. registrar a presença dos alunos nas sessões;
2. emitir, depois do fim da sessão, um certificado referente àquela sessão.

---

## 0. Situação da implementação (22/11/2026)

**Implementado na `athia2`, ainda sem commit.** As decisões tomadas estão na seção 6.

**O que mudou**

| Item | Como ficou |
|---|---|
| Presença | QR Code da inscrição (opção A) e lista de chamada (opção C). O registro abre 30 min antes do início. O QR vale até o fim da sessão; a lista de chamada, até 24 h depois do fim |
| Sem conta, sem participação | O assistente **não registra mais extra sem conta**: a pessoa precisa se cadastrar antes. O extra na porta já sai com presença |
| Cancelamento | Inscrição com presença registrada não pode ser cancelada (nem pelo aluno, nem pelo organizador) |
| Certificado da sessão | Emitido **1 hora após o fim da sessão** para quem teve presença. Modelo único (opção 1), PDF gerado com Flying Saucer + OpenPDF |
| Certificado do evento | Emitido para quem teve presença em **todas** as sessões do evento, 1 hora após o fim da última. Carga horária = soma das sessões |
| Emissão | Tarefa agendada a cada 5 min. O organizador também pode rodar na hora. Notificação no sistema e por e-mail |
| Verificação | Pública, pelo código impresso no certificado |
| Revogação | O organizador revoga com motivo. Certificado revogado não é baixado nem reemitido |

**Banco:** nova migração `V4__presenca_e_certificados.sql` (colunas de presença em `inscricao` e tabela `certificado`).

**Configuração (`application.yml`):** `app.presenca.*` e `app.certificado.*`, com os prazos acima.

**Rotas novas**

| Rota | Quem acessa |
|---|---|
| `GET /api/inscricoes/{id}/checkin` | Aluno dono da inscrição (código para gerar o QR) |
| `POST /api/assistente/presencas` `{ "codigo": "..." }` | Assistente / organizador (leitura do QR) |
| `GET /api/assistente/sessoes/{id}/chamada` | Assistente / organizador |
| `POST /api/assistente/inscricoes/{id}/presenca` | Assistente / organizador (lista de chamada) |
| `DELETE /api/gestao/inscricoes/{id}/presenca` | Organizador |
| `GET /api/certificados/meus` | Logado (só os próprios) |
| `GET /api/certificados/{id}/pdf` | Dono ou organizador |
| `GET /api/certificados/verificar/{codigo}` | **Público** |
| `GET /api/gestao/eventos/{id}/certificados` | Organizador |
| `POST /api/gestao/certificados/{id}/revogar` `{ "motivo": "..." }` | Organizador |
| `POST /api/gestao/certificados/emitir-pendentes` | Organizador |

A rota `POST /api/assistente/sessoes/{id}/extras` mudou: o corpo agora é só `{ "email": "..." }`.

**Testes:** 65 testes unitários passando. O teste de integração novo (`CertificadoEmissaoIT`), que testa a migração e as consultas SQL num PostgreSQL real, **ainda não rodou**: precisa do Docker (`mvn verify`).

**Materiais (slides) e relatórios** — adicionados depois, para os pedidos do professor:

| Item | Como ficou |
|---|---|
| Materiais | O organizador envia arquivos por sessão (Sessões → Materiais). Até 20 MB: PDF, PowerPoint, Word, Excel, ODP/ODT/ODS, TXT, ZIP e imagens (`app.materiais.*`). Ficam no próprio PostgreSQL (migração `V5`), sem precisar de disco ou serviço extra |
| Quem vê os materiais | Organizador e assistente sempre; participante só com inscrição **confirmada** na sessão. Os confirmados são avisados (notificação e e-mail) quando chega material novo |
| Relatórios (aba Relatórios) | Resumo do evento em PDF (vagas, confirmadas, presenças, comparecimento e certificados por sessão); inscrições e certificados do evento em CSV; presença de cada sessão em CSV e em PDF (lista para imprimir, com coluna de assinatura) |

Rotas novas: `POST /api/gestao/sessoes/{id}/materiais` (multipart: `arquivo`, `titulo`), `DELETE /api/gestao/materiais/{id}`, `GET /api/materiais/sessoes/{id}`, `GET /api/materiais/{id}/arquivo` e `GET /api/gestao/relatorios/...` (`eventos/{id}/resumo.pdf`, `eventos/{id}/inscricoes.csv`, `eventos/{id}/certificados.csv`, `sessoes/{id}/presenca.csv`, `sessoes/{id}/presenca.pdf`).

**O que ficou de fora (pode entrar depois)**

- **Front-end:** não existe na `athia2`. As telas de QR Code, lista de chamada e "Meus certificados" ainda precisam ser feitas. O QR é gerado no navegador a partir do código devolvido por `/checkin`.
- **Painel do organizador:** mostra as presenças, mas ainda não mostra os certificados emitidos.
- **Texto e assinatura por evento** (opção 2 da seção 4.2) e carga horária diferente da duração da sessão.

---

## 1. Tipos de usuário e autorizações (como está hoje)

O papel fica em `Usuario.papel` (`user/entities/enums/PapelUsuario`) e vai dentro do token JWT. Existem **três papéis**:

| Papel | Quem é | Como recebe o papel |
|---|---|---|
| `PARTICIPANTE` | Aluno ou convidado | Automático: todo cadastro (senha ou Microsoft) nasce participante |
| `ASSISTENTE` | Quem fica na porta da sessão | Um organizador altera o papel |
| `ORGANIZADOR` | Quem administra o sistema | Um organizador altera o papel (os primeiros vêm da migração `V3`) |

### 1.1 O que cada papel pode acessar

As regras de rota ficam em `security/SecurityConfig`. **Todos os papéis também podem se inscrever em sessões**, porque essas rotas só exigem estar logado.

| Rota | Sem login | Participante | Assistente | Organizador |
|---|:-:|:-:|:-:|:-:|
| `POST /api/auth/login`, `/cadastro`, `GET /microsoft` | ✅ | ✅ | ✅ | ✅ |
| `GET /api/auth/me`, `POST /renovar`, `PUT /senha` | ❌ | ✅ | ✅ | ✅ |
| `GET /api/catalogo/eventos`, `/sessoes` | ❌ | ✅ | ✅ | ✅ |
| `POST /api/inscricoes`, `DELETE /{id}`, `GET /minhas` | ❌ | ✅ | ✅ | ✅ |
| `/api/notificacoes/**` | ❌ | ✅ | ✅ | ✅ |
| `GET /api/assistente/sessoes` (sessões do dia) | ❌ | ❌ | ✅ | ✅ |
| `POST /api/assistente/sessoes/{id}/extras` | ❌ | ❌ | ✅ | ✅ |
| `/api/campi`, `/predios`, `/espacos`, `/eventos`, `/sessoes` (CRUD) | ❌ | ❌ | ❌ | ✅ |
| `/api/gestao/**` (dashboard, inscritos, cancelar inscrição) | ❌ | ❌ | ❌ | ✅ |
| `/api/usuarios/**` (listar, alterar papel) | ❌ | ❌ | ❌ | ✅ |

### 1.2 Regras de autorização que ficam nos services (e não nas rotas)

- **Inscrições:** o participante só cancela as **próprias** inscrições (`InscricaoService.cancelarPeloParticipante`).
- **Notificações:** cada um só marca como lidas as **próprias** notificações (`NotificacaoService`).
- **Papéis:** um organizador **não pode alterar o próprio papel** (`UsuarioService.alterarPapel`). Isso evita que o último organizador se rebaixe por engano.

### 1.3 Diferenças em relação à documentação

Os documentos em `docs/` da `main` citam papéis que **não existem no código**: Monitor/Voluntário, Palestrante e Mestre de Cerimônia. Também prevêem um "monitor designado a um evento específico" (UC07 e UC11, extensão 4a).

No código, o `ASSISTENTE` é **global**: ele vê e atua em **todas** as sessões do dia, não só nas de um evento. Palestrante e monitor existem apenas como texto livre na sessão (`nomePalestrante`, `nomeMonitor`).

Isso importa para a presença (seção 3): quem pode registrar presença em qual sessão.

---

## 2. O que já existe e ajuda

- **Ciclo da inscrição:** `CONFIRMADA`, `EM_ESPERA` e `CANCELADA` (`StatusInscricao`). Pelas regras de negócio da documentação (RN07 e RN09), só inscrição `CONFIRMADA` pode gerar presença e certificado.
- **Momento da sessão:** `MomentoSessao` (`FUTURA`, `EM_ANDAMENTO`, `ENCERRADA`), calculado a partir de data e hora.
  - **Atenção:** hoje a aba "Já participei" de "Minhas inscrições" usa só o horário (sessão `ENCERRADA`), **não presença real**. Ela vai precisar mudar.
- **Extras na porta:** o assistente já registra quem chega e encontra vaga (`InscricaoService.registrarExtra`). Na prática, um extra **é alguém que estava presente**.
- **Inscrições sem conta:** existem inscrições sem usuário (extra sem conta, só com `nome_externo` e `email_externo`). Isso afeta a emissão de certificado (seção 4.5).
- **Notificações e e-mail:** já existem (`NotificacaoService` e o e-mail via Brevo). Servem para avisar "seu certificado está disponível".
- **Relógio injetável:** existe um `Clock` configurado (`shared/config/TempoConfig`), o que deixa testar regras de horário sem depender da hora real.
- **Documentação:** já descreve presença e certificado.
  - US07 / UC11: validar check-in.
  - US08: emitir certificado com nome, evento, data, carga horária e código único (RN10).
  - UC12: o participante consulta seus certificados.
  - UC13: conferir a validade pelo código.
  - US09: o dashboard mostra presenças e certificados emitidos.

---

## 3. Presença

### 3.1 Opções de como registrar

| Opção | Como funciona | Prós | Contras |
|---|---|---|---|
| **A. QR Code da inscrição** (recomendada) | Cada inscrição confirmada tem um código. O aluno mostra o QR no celular e o assistente lê com a câmera na tela que ele já usa | Bate com a US07 e a UC11. Rápido na porta. Difícil de fraudar | Precisa de leitor de QR no front (uma biblioteca JS resolve) |
| **B. Código da sessão** | O organizador projeta um código ou QR da sessão, válido só durante a sessão, e o aluno digita no próprio celular | Não precisa de ninguém na porta | Fácil de repassar para quem não está na sala |
| **C. Lista de chamada** | O organizador ou assistente marca presença na lista de inscritos da sessão | Simples. Serve de plano B quando o celular não funciona | Lento em sessões grandes |

**Recomendação:** usar **A como fluxo principal e C como plano B**, ambas usando a mesma regra no backend. A opção B pode vir depois, como modo opcional para sessões online.

### 3.2 Regras propostas

- **Só inscrição confirmada:** presença apenas em inscrição `CONFIRMADA` (RN07). Inscrição `EM_ESPERA` ou `CANCELADA` é recusada com uma mensagem clara.
- **Janela de horário:** de **X minutos antes do início** até o **fim da sessão**. O valor de X é configurável no `application.yml`; sugestão de 30 minutos. Para a lista de chamada (C), dá para permitir até Y horas depois do fim, para corrigir esquecimentos.
- **Sem duplicidade:** uma presença por inscrição. Uma segunda leitura responde "presença já registrada às HH:MM" (UC11, extensão 3b).
- **Extras:** extra registrado na porta **já nasce presente**.
- **Desfazer:** o organizador pode remover uma presença marcada por engano, até a emissão do certificado. Depois da emissão, só revogando o certificado (seção 4.6).
- **Cancelamento:** depois que a presença é registrada, a inscrição não pode mais ser cancelada. Isso já vale na prática, porque não se cancela depois do início da sessão.
- **Sessões online:** aceitar presença por código da sessão (opção B) ou pela lista de chamada. Fica para decidir (seção 6).

### 3.3 Modelo de dados

A presença é **um fato da inscrição** (relação de um para um). A sugestão é guardá-la em **colunas da própria tabela `inscricao`**, em vez de criar uma tabela nova:

```sql
-- V4__presenca.sql
alter table inscricao
    add column codigo_checkin        uuid not null default gen_random_uuid(),
    add column presente_em           timestamptz,
    add column presenca_registrada_por_id bigint references usuario(id);

create unique index uk_inscricao_codigo_checkin on inscricao (codigo_checkin);

-- presença só em inscrição confirmada
alter table inscricao add constraint chk_inscricao_presenca_confirmada
    check (presente_em is null or status = 'CONFIRMADA');
```

O `codigo_checkin` é o que vai dentro do QR Code. Ele é um UUID aleatório, e não o id da inscrição, para não ser possível adivinhar o código de outra pessoa.

Uma tabela separada `presenca` só vale a pena se houver **várias presenças por inscrição**, por exemplo entrada e saída para calcular horas reais, ou chamada no começo e no fim. Ver a decisão D2 na seção 6.

### 3.4 Mudanças no código (módulo `registration`)

- **`Inscricao`:** novos campos e os métodos `registrarPresenca(Usuario por, Instant agora)` e `removerPresenca()`, com as regras da 3.2 dentro da entidade, como as outras transições já fazem.
- **`InscricaoService`:**
  - `registrarPresencaPorCodigo(codigo, responsavelId)`
  - `registrarPresenca(inscricaoId, responsavelId)`
  - `removerPresenca(inscricaoId)`

  Todos travam a inscrição no banco, como as operações de vaga já fazem, para que duas leituras ao mesmo tempo não registrem a presença duas vezes.
- **`registrarExtra`:** passa a marcar a presença junto.
- **`AssistenteController`:**
  - `POST /api/assistente/presencas` com o corpo `{ "codigo": "<uuid>" }` (leitura do QR).
  - `POST /api/assistente/inscricoes/{id}/presenca` (chamada manual).
- **`GestaoInscricoesController`:** `DELETE /api/gestao/inscricoes/{id}/presenca`, para o organizador desfazer.
- **`InscricaoController`:** `GET /api/inscricoes/{id}/checkin` devolve o código para o aluno gerar o QR. Só o dono da inscrição pode ver.
- **DTOs:** incluir `presenteEm` em `MinhaInscricaoResponse` e `InscricaoGestaoResponse`. Incluir a contagem de presentes em `DashboardSessaoResponse` e `DashboardEventoResponse` (US09).
- **"Minhas inscrições":** a aba "Já participei" passa a considerar a presença, e não só o horário.

---

## 4. Certificados

### 4.1 Por sessão ou por evento?

Você pediu um certificado **referente a cada aula (sessão)**. A documentação (UC12) fala em "um por evento". As duas coisas podem conviver:

- **Por sessão** (base, recomendado): um certificado por inscrição com presença. É o que você descreveu.
- **Por evento** (extra, opcional): um certificado único do evento, somando a carga horária das sessões em que o aluno esteve presente. Dá para fazer depois, reaproveitando os dados dos certificados por sessão.

### 4.2 Como cada sessão tem o "seu" certificado: opções

O ponto central é que **o certificado é gerado a partir de um modelo, preenchido com os dados de cada sessão**. Ninguém precisa desenhar um certificado por aula.

| Opção | Como funciona | Esforço | Flexibilidade |
|---|---|---|---|
| **1. Modelo único do sistema** | Um layout fixo (logo do Mackenzie e da FCI, texto padrão) preenchido com: nome do aluno, título da sessão, tipo (palestra, oficina...), evento, data, carga horária, palestrante e código | Baixo | Todas as sessões ficam com o mesmo visual |
| **2. Modelo único com texto por evento ou sessão** (recomendada) | O mesmo layout da opção 1. O organizador pode escrever um texto próprio, com marcadores como `{nome}`, `{sessao}` e `{carga_horaria}`, e escolher a assinatura (nome e cargo) no evento. A sessão pode sobrescrever o texto do evento | Médio | Bom: cada evento ou sessão tem seu texto e assinatura |
| **3. Imagem de fundo por evento** | Além da opção 2, o organizador sobe uma imagem de fundo (arte do evento) e o sistema escreve os dados por cima | Alto | Máxima, mas exige guardar arquivos (Supabase Storage ou similar) e cuidar do posicionamento do texto |

**Recomendação:** começar pela **opção 1**, já deixando os campos da **opção 2** na tabela `evento`. A opção 3 só se o cliente pedir arte personalizada.

### 4.3 Como gerar o PDF

- **Sugestão:** **OpenPDF** com **Flying Saucer** (`org.xhtmlrenderer:flying-saucer-openpdf`). O certificado é escrito como **HTML e CSS** (mais fácil para o grupo editar) e convertido em PDF no backend.
- **Alternativa:** **JasperReports**. Tem editor visual de modelo, mas é mais pesado e tem mais curva de aprendizado.
- **PDF gerado na hora, não guardado:** o sistema salva só o **registro** do certificado (dados e código) e gera o PDF toda vez que alguém baixa. Assim não é preciso guardar arquivos e o servidor gratuito do Render não enche.
- **Dados congelados:** o registro guarda uma **cópia dos dados** do momento da emissão (nome, título, data, carga horária). Se a sessão for editada depois, o certificado já emitido não muda.

### 4.4 Quando emitir

| Opção | Como funciona |
|---|---|
| **a. Tarefa agendada** (recomendada) | Um `@Scheduled` roda a cada X minutos e emite os certificados das sessões que já terminaram e têm presenças sem certificado. Depois manda notificação e e-mail com o link |
| **b. Sob demanda** | O certificado é criado na primeira vez que o aluno abre a sessão encerrada em "Meus certificados" |

A opção (a) atende a frase "após o fim da sessão o aluno deverá receber". A emissão precisa ser **idempotente**: um índice único em `inscricao_id` impede certificado duplicado, mesmo se a tarefa rodar duas vezes (RN10).

O servidor gratuito do Render "dorme" quando fica sem acesso. Por isso a tarefa pode atrasar, e o fluxo (b) pode ser mantido como garantia: se o aluno abrir antes da tarefa rodar, o certificado é emitido na hora.

### 4.5 Quem participou sem conta

Extras sem conta têm nome e e-mail, mas não conseguem entrar no sistema. Duas opções:

- enviar o certificado **por e-mail**, com um link público de download baseado no código de verificação; ou
- não emitir certificado para quem não tem conta, e pedir na porta que a pessoa se cadastre.

Ver a decisão D5.

### 4.6 Modelo de dados

```sql
-- V5__certificados.sql
create table certificado (
    id                  bigint generated always as identity primary key,
    inscricao_id        bigint not null references inscricao(id),
    codigo              varchar(20) not null,        -- ex.: "FCI-7K3Q-9M2X", mostrado no PDF
    -- dados congelados no momento da emissão
    nome_participante   varchar(150) not null,
    email_participante  varchar(254) not null,
    titulo_sessao       varchar(200) not null,
    tipo_sessao         varchar(40)  not null,
    titulo_evento       varchar(200) not null,
    data_sessao         date not null,
    carga_horaria_min   integer not null,
    nome_palestrante    varchar(200),
    emitido_em          timestamptz not null default now(),
    revogado_em         timestamptz,
    motivo_revogacao    text
);
create unique index uk_certificado_inscricao on certificado (inscricao_id);
create unique index uk_certificado_codigo    on certificado (codigo);

-- carga horária: por padrão é a duração da sessão; o organizador pode informar outra
alter table sessao add column carga_horaria_min integer;   -- nulo = usar a duração

-- opção 2 da seção 4.2 (texto e assinatura por evento; a sessão pode sobrescrever o texto)
alter table evento add column texto_certificado text,
                   add column assinatura_nome  varchar(150),
                   add column assinatura_cargo varchar(150);
alter table sessao add column texto_certificado text;
```

Sobre o código de verificação: use um código **curto e legível**, sem caracteres que se confundem (0/O, 1/I), gerado de forma aleatória. Ele aparece impresso no PDF e é digitado pela pessoa na página de verificação.

### 4.7 Mudanças no código: novo módulo `certificate`

Seguindo a estrutura da `athia2`:

```
certificate/
├── controllers/  CertificadoController, VerificacaoCertificadoController
├── dtos/         CertificadoResponse, VerificacaoCertificadoResponse
├── entities/     Certificado
├── repositories/ CertificadoRepository
└── services/     CertificadoService (emitir, listar, revogar)
                  GeradorPdfCertificado (HTML → PDF)
                  EmissaoAutomaticaCertificados (@Scheduled)
```

Rotas sugeridas:

| Rota | Quem acessa |
|---|---|
| `GET /api/certificados/meus` | Participante (só os próprios) |
| `GET /api/certificados/{id}/pdf` | Dono do certificado ou organizador |
| `GET /api/certificados/verificar/{codigo}` | Decisão D4 (público ou só organizador) |
| `GET /api/gestao/eventos/{id}/certificados` | Organizador |
| `POST /api/gestao/certificados/{id}/revogar` | Organizador |

Outros ajustes:

- `SecurityConfig`: liberar ou proteger as rotas novas conforme a tabela acima.
- `pom.xml`: adicionar `flying-saucer-openpdf` e habilitar o agendamento (`@EnableScheduling` em `shared/config`).
- Recursos: modelo HTML do certificado em `src/main/resources/templates/certificado.html`, com logo e fontes em `resources/certificado/`.
- `NotificacaoService`: novo tipo de aviso "certificado disponível", com e-mail.

---

## 5. Ordem sugerida de implementação

1. **Migração `V4` e presença na entidade `Inscricao`**, com testes unitários das regras da 3.2 (janela de horário, só confirmada, sem duplicidade).
2. **Rotas de presença** (QR e lista de chamada) e extra já marcado como presente.
3. **Presença nos DTOs, no dashboard e na aba "Já participei"**.
4. **Migração `V5` e entidade `Certificado`**, com emissão idempotente e dados congelados, com testes.
5. **Geração do PDF** (opção 1 da 4.2) e as rotas "meus certificados" e "baixar PDF".
6. **Tarefa agendada, notificação e e-mail**.
7. **Página de verificação pelo código** e revogação.
8. **Opcional:** texto e assinatura por evento (opção 2), certificado consolidado do evento e presença por código da sessão para sessões online.
9. **Testes de integração** (`*IT`, com Testcontainers): presença simultânea (duas leituras do mesmo QR ao mesmo tempo) e emissão sem duplicidade.

---

## 6. Decisões

| # | Pergunta | Decisão |
|---|---|---|
| D1 | Qual forma de registrar presença (seção 3.1)? | **Grupo:** opção A (QR) e C (lista de chamada) |
| D2 | Presença única ou entrada e saída (horas reais)? | Adotada a sugestão: presença única, carga horária pela duração da sessão |
| D3 | O assistente pode registrar presença em qualquer sessão ou só nas de eventos designados a ele? | Adotada a sugestão: qualquer sessão (como já era com os extras) |
| D4 | A verificação do certificado pelo código é pública ou só para organizador? | Adotada a sugestão: pública, sem mostrar e-mail |
| D5 | Quem participou sem conta recebe certificado? | **Grupo:** não pode participar sem conta. O extra na porta passou a exigir conta |
| D6 | Certificado só por sessão ou também por evento? | **Grupo:** por sessão e também por evento, para quem assistiu todas as sessões. Implementado só para eventos com 2 ou mais sessões, porque com uma só ele repetiria o da sessão (`app.certificado.minimo-sessoes-evento`) |
| D7 | Qual visual do certificado (seção 4.2)? | **Grupo:** opção 1 (modelo único) |
| D8 | Como funciona a presença em sessão online? | Por enquanto, lista de chamada. O código da sessão (opção B) não foi feito |
| D9 | Criar os papéis Palestrante e Monitor da documentação? | Fora do escopo |
| — | Quando emitir? | **Grupo:** 1 hora após o fim da sessão (tarefa agendada) |
| — | Como gerar o PDF? | **Grupo:** OpenPDF (via Flying Saucer, HTML → PDF) |

**Ponto de atenção sobre o certificado do evento:** "todas as sessões" quer dizer todas as sessões cadastradas no evento. Se um evento tiver sessões **no mesmo horário**, ninguém consegue assistir a todas, porque o sistema não deixa se inscrever em duas sessões simultâneas. Nesses eventos ninguém recebe o certificado do evento. Se isso for comum, a regra precisa mudar (por exemplo, sessões marcadas como "obrigatórias para o certificado do evento").
