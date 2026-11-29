# Auditório Inteligente — Documento de uso

Versão: **Sprint 4 — Versão final** (tag `SPRINT4`)
Endereço: https://astonishing-compassion-production-d800e6f5.up.railway.app

O Auditório Inteligente organiza os eventos da FCI: cadastro dos locais, eventos e sessões,
inscrição dos alunos, presença por QR Code, certificados, slides das sessões e relatórios.
Para colocar o sistema no ar, veja o [Documento de implantação](IMPLANTACAO.md).

---

## 1. Quem usa o sistema

| Papel | Quem é | O que faz |
|---|---|---|
| **Participante** | Aluno ou convidado | Se inscreve nas sessões, mostra o QR Code na entrada, baixa slides e certificados |
| **Assistente** | Quem fica na porta das sessões | Tudo do participante, mais registrar presença (QR Code ou lista de chamada) e registrar extras |
| **Organizador** | Quem administra | Tudo acima, mais cadastros, painel, materiais, certificados, relatórios e papéis dos usuários |

Toda conta nova começa como **Participante**. Um organizador muda o papel na aba **Usuários**, e a
mudança vale quando a pessoa recarregar a página.

---

## 2. Entrar no sistema

- **Criar conta:** na tela inicial, aba **Criar conta**: nome, e-mail e senha (mínimo de 6 caracteres).
- **Entrar:** e-mail e senha, ou **Entrar com Microsoft**, quando o botão aparecer.
- **Trocar senha:** botão **Trocar senha** no topo da tela.
- **Sininho:** mostra quantos avisos não lidos você tem. Clique nele para abrir as Notificações.

O login vale por 8 horas. Depois disso, o sistema pede para entrar de novo.

---

## 3. Participante

### 3.1 Inscrever-se

1. Abra a aba **Catálogo**.
2. Use os filtros (evento, tipo, formato, datas, busca, "só com vagas") e clique em **Filtrar**.
3. No cartão da sessão, clique em **Inscrever-se**.
   - Com vaga: a inscrição fica **Confirmada**.
   - Sessão lotada: o botão vira **Entrar na fila de espera**. Se abrir uma vaga, a inscrição é
     confirmada sozinha e você recebe um aviso.

**Regras:**
- Só dá para se inscrever até a sessão começar.
- Não dá para se inscrever em duas sessões no mesmo horário. Para trocar, cancele uma delas.
- Uma inscrição por sessão.

### 3.2 Minhas inscrições

A aba **Minhas inscrições** separa as inscrições em:

| Aba | O que mostra |
|---|---|
| Atual | Sessões acontecendo agora |
| Inscrito | Sessões futuras |
| Já participei | Sessões encerradas em que sua presença foi registrada |
| Sem presença | Sessões encerradas em que sua presença não foi registrada |
| Canceladas | Inscrições canceladas |

Botões de cada inscrição:
- **QR Code:** abre o código para mostrar na entrada (seção 3.3).
- **Materiais:** slides e arquivos da sessão (seção 3.4).
- **Cancelar:** libera a vaga para a próxima pessoa da fila. Só aparece antes de a sessão começar e
  enquanto não houver presença registrada.

### 3.3 Presença na sessão

1. Ao chegar, abra **Minhas inscrições → QR Code** da sessão.
2. Mostre a tela para o assistente na entrada.
3. Se a câmera dele não ler, ele pode digitar o código que aparece embaixo do QR.

A presença pode ser registrada a partir de **30 minutos antes** do início. Só inscrições confirmadas
recebem presença: quem está na fila de espera não recebe.

### 3.4 Materiais (slides)

Em **Minhas inscrições → Materiais**, você vê e baixa os arquivos que a organização compartilhou.
Os materiais ficam disponíveis para quem tem inscrição confirmada, antes, durante e depois da sessão.
Quando chega material novo, você recebe um aviso.

### 3.5 Certificados

- O certificado de cada sessão fica disponível **1 hora depois do fim dela**, se a sua presença foi
  registrada.
- Quem esteve presente em **todas as sessões** de um evento recebe também o certificado do evento, com a
  soma das cargas horárias.
- Na aba **Meus certificados**:
  - **Baixar PDF:** o certificado pronto para imprimir.
  - **Copiar link de verificação:** link que qualquer pessoa usa para confirmar que o certificado é
    verdadeiro (seção 6).

Você recebe um aviso quando cada certificado fica disponível.

---

## 4. Assistente (porta do evento)

Use a aba **Porta do evento**, pensada para o celular. Ela mostra as sessões de hoje, com vagas,
confirmados, extras e presentes.

### 4.1 Ler o QR Code

1. Toque em **Ler QR Code de presença** e permita o uso da câmera.
2. Aponte para o QR Code do aluno. O resultado aparece na hora:
   - ✔ nome do aluno e sessão: presença registrada;
   - ✖ motivo: por exemplo, presença já registrada, inscrição na fila, fora do horário.
3. O leitor continua aberto para o próximo aluno.

Sem câmera: digite o código que aparece embaixo do QR no campo **"Sem câmera?"**.

O QR Code vale de 30 minutos antes do início até o fim da sessão.

### 4.2 Lista de chamada

Plano B, quando o QR não funcionar ou alguém esqueceu de registrar:

1. No cartão da sessão, toque em **Lista de chamada**.
2. Busque o aluno pelo nome ou e-mail.
3. Toque em **Marcar presença**.

A lista de chamada aceita presença até **24 horas depois** do fim da sessão.

### 4.3 Extras

Quem chega sem inscrição pode entrar como **extra**, se:
- a sessão já começou;
- ainda há vaga;
- a pessoa **tem conta** no sistema (se não tiver, ela cria a conta na hora pelo celular).

No cartão da sessão, digite o e-mail da conta da pessoa e toque em **Registrar extra**. Ela entra
confirmada e já com presença.

---

## 5. Organizador

### 5.1 Cadastros

Cadastre nesta ordem, porque cada item depende do anterior:

1. **Campus** → 2. **Prédios** → 3. **Espaços** → 4. **Eventos** → 5. **Sessões**

- **Espaços:** físico (com prédio e capacidade), online (com plataforma e link) ou híbrido.
- **Sessões:** sempre dentro do período do evento, com espaço e número de vagas.
- O sistema não deixa cadastrar duas sessões no mesmo espaço físico e horário. Espaços online não têm
  essa restrição.
- Para excluir um evento que já tem sessões, o sistema pede um motivo e **cancela** o evento. Os
  inscritos são avisados.

### 5.2 Dashboard

Mostra, por evento e por sessão: confirmadas, extras, fila, canceladas e presentes.

- **Chamada:** abre a lista de chamada da sessão.
- **Inscritos / Todos os inscritos:** lista com situação e presença de cada pessoa. Nela dá para:
  - **Marcar presença**;
  - **Remover presença** marcada por engano (só se o certificado ainda não foi emitido; se já foi,
    revogue o certificado antes);
  - **Cancelar** a inscrição (a pessoa é avisada).

### 5.3 Materiais (slides)

1. Aba **Sessões** → escolha o evento → botão **Materiais** da sessão.
2. Escolha o arquivo e, se quiser, um título.
3. **Enviar para os inscritos.** Quem está confirmado na sessão recebe um aviso.

Limite de **20 MB** por arquivo. Tipos aceitos: PDF, PowerPoint, Word, Excel, formatos do LibreOffice,
TXT, ZIP e imagens. Para tirar um arquivo, use o ícone de lixeira.

### 5.4 Certificados

Na aba **Certificados**, escolha o evento:
- A lista mostra todos os certificados emitidos, com o código e a situação.
- **PDF:** baixa o certificado de qualquer participante.
- **Revogar:** cancela um certificado emitido por engano, com um motivo. Ele deixa de ser baixado e
  aparece como revogado na verificação. Certificado revogado não é emitido de novo.
- **Emitir pendentes agora:** adianta a emissão automática. Só emite o que já passou de 1 hora após o
  fim da sessão.

### 5.5 Relatórios

Na aba **Relatórios**, escolha o evento:

| Relatório | Formato | Conteúdo |
|---|---|---|
| Resumo do evento | PDF | Vagas, confirmadas, presenças, % de comparecimento, fila e certificados, por sessão e no total |
| Inscrições | CSV | Todas as inscrições do evento, com a presença de cada uma |
| Certificados | CSV | Certificados emitidos, válidos e revogados |
| Presença da sessão — Lista | PDF | Lista para imprimir, com coluna de assinatura |
| Presença da sessão — Planilha | CSV | Inscritos da sessão com a presença |

Os arquivos CSV abrem direto no Excel. Imprima as listas em PDF antes do evento: elas servem de reserva
se a internet falhar.

### 5.6 Usuários

A aba **Usuários** lista todas as contas. Para mudar o papel de alguém, escolha o novo papel na linha
da pessoa. Ninguém consegue mudar o próprio papel.

Para **excluir uma conta** (por exemplo, contas de teste), use o ícone de lixeira da linha. Regras:
- Ninguém exclui a própria conta.
- As inscrições e notificações da pessoa são apagadas junto. Se ela ocupava uma vaga confirmada, o
  primeiro da fila de espera é confirmado e avisado.
- Contas com histórico que precisa ficar guardado **não podem ser excluídas**:
  - quem tem presença registrada ou certificado emitido;
  - quem já atuou como assistente ou organizador (registrou presenças ou extras, enviou materiais ou
    revogou certificados).

  Nesses casos, mude o papel da pessoa para Participante.

---

## 6. Verificar um certificado (sem login)

Qualquer pessoa, como uma empresa ou a coordenação, confere um certificado:
1. Abra o link impresso no certificado, ou `<endereço do sistema>/verificar.html`.
2. Digite o código de verificação (ex.: `7K3Q-9M2X-HD4P`).

A página mostra se o certificado é **válido** ou **revogado**, com participante, sessão ou evento, data
e carga horária.

---

## 7. Avisos que o sistema envia

Os avisos aparecem no sininho e, se o envio de e-mail estiver configurado, também por e-mail.

| Situação | Quem recebe |
|---|---|
| Vaga liberada: inscrição saiu da fila e foi confirmada | O participante |
| Inscrição cancelada pela organização | O participante |
| Evento cancelado (com o motivo) | Todos os inscritos |
| Novo material compartilhado | Os confirmados na sessão |
| Certificado disponível | O participante |

---

## 8. Perguntas frequentes

**Fiquei na fila de espera. Preciso fazer algo?**
Não. Se abrir uma vaga antes de a sessão começar, você é confirmado sozinho e recebe um aviso.

**Cheguei e meu QR Code não lê.**
Peça ao assistente para digitar o código que aparece embaixo do QR, ou para marcar sua presença pela
lista de chamada.

**Fui à sessão, mas ela aparece em "Sem presença".**
A presença não foi registrada. Procure a organização: a lista de chamada aceita correção até 24 horas
depois do fim da sessão.

**Meu certificado não apareceu.**
Ele sai 1 hora depois do fim da sessão, e só se a presença foi registrada. O certificado do evento
exige presença em todas as sessões dele.

**Posso cancelar depois de a sessão começar?**
Não. O cancelamento só vale até o início, e nunca depois de a presença ser registrada.

**Por que não consigo me inscrever em duas sessões?**
Elas acontecem no mesmo horário. Cancele uma para se inscrever na outra.
