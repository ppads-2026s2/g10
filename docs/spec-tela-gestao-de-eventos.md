# Spec — Tela "Gestão de Eventos"

**Pedido por:** professor, em sala (ajuste ao que já havia sido combinado)
**Para:** trio de frontend (Figma → implementação)
**Backend correspondente:** `EventoController` (`/api/eventos`), já implementado nesta entrega (SPRINT2)

---

## 1. O que a tela precisa ter

A tela reúne as 4 operações sobre Evento:

1. **Cadastrar** (já existe no Figma — tela "Criar Novo Evento")
2. **Listar** (nova)
3. **Alterar** (nova)
4. **Excluir** (nova)

## 2. Listar

Uma tabela/lista com os eventos cadastrados, mostrando pelo menos:

| Coluna | Origem |
|---|---|
| Título | `titulo` |
| Período | `dataInicio` – `dataFim` |
| Status | `status` (badge: ABERTO / ENCERRADO / CANCELADO) |
| Ações | botões Alterar / Excluir |

- Chamada: `GET /api/eventos`
- Um evento `CANCELADO` deve mostrar visualmente o motivo do cancelamento (ex.: tooltip ou linha expansível com `motivoCancelamento`).
- Sugestão: permitir filtrar por status.

## 3. Alterar

Reaproveita o mesmo formulário de "Criar Novo Evento" (título, descrição, data início, data fim), pré-preenchido.

- Chamada: `PUT /api/eventos/{id}`
- Campos: `titulo`, `descricao`, `dataInicio`, `dataFim` (mesmo formato do cadastro).
- **Não altera sessões** — as sessões do evento são geridas separadamente (tela de Sessão/Sub-evento).

## 4. Excluir — regra de negócio importante

Esta é a parte que precisa de cuidado na experiência de usuário, porque o backend se comporta de forma diferente dependendo do estado do evento:

| Situação do evento | O que a tela deve fazer |
|---|---|
| **Nenhuma sessão cadastrada ainda** | Excluir direto, com uma confirmação simples ("Tem certeza que deseja excluir o evento X?"). |
| **Tem sessão(ões) cadastrada(s), nenhuma começou ainda** | Abrir um modal pedindo o **motivo do cancelamento** (campo de texto obrigatório). Ao confirmar, o evento não é apagado de fato — ele é **cancelado** e os participantes inscritos (quando essa funcionalidade existir) serão avisados com esse motivo. |
| **Alguma sessão já começou** (ou já terminou)| **Bloquear a exclusão.** O botão de excluir deve mostrar essa restrição — ex.: desabilitar o botão com um tooltip "Não é possível excluir: o evento já está em andamento ou foi concluído" — ou permitir o clique e mostrar o erro retornado pela API. |

- Chamada: `DELETE /api/eventos/{id}?motivo=<texto>` (motivo só é obrigatório no segundo caso da tabela acima)
- Respostas da API que a tela deve tratar:
  - `204 No Content` → sucesso (excluído ou cancelado)
  - `409 Conflict` → regra de negócio violada (evento já em andamento/concluído, ou faltou o motivo); a mensagem de erro vem em `mensagem` no corpo da resposta e pode ser exibida direto ao usuário.

> **Nota:** por enquanto não existe cadastro de participantes/inscrições no sistema (isso é escopo futuro), então o aviso automático aos inscritos ainda não foi implementado — mas o cancelamento com motivo já está pronto no backend para quando essa parte existir.

## 5. Reconciliação com o formulário atual de "Criar Novo Evento"

O formulário do Figma tem campos de Local/Data/Horário/Vagas que, no modelo atual, pertencem à **Sessão**, não ao Evento. Combinado anteriormente: os campos do formulário principal criam automaticamente a "sessão principal" do evento; a seção de sub-eventos/sessões adiciona sessões extras. Essa reconciliação continua valenda para a tela de Gestão de Eventos — o formulário de "Alterar" evento não deve reexibir Local/Horário/Vagas, pois esses campos agora vivem na tela de Sessão.

## 6. Referência de contrato da API

```
GET    /api/eventos              → lista todos
GET    /api/eventos/{id}         → busca um
POST   /api/eventos              → cria { titulo, descricao, dataInicio, dataFim }
PUT    /api/eventos/{id}         → altera { titulo, descricao, dataInicio, dataFim }
DELETE /api/eventos/{id}?motivo= → exclui ou cancela (ver regra na seção 4)
```

Campos de resposta (`EventoResponse`): `id, titulo, descricao, dataInicio, dataFim, status, motivoCancelamento, canceladoEm`.

## 7. Protótipo no Figma

Arquivo do protótipo: [PADS — Figma](https://www.figma.com/design/VzhW39GUDFuyvEEbRnOLRT/PADS)

Telas relacionadas a eventos, exportadas do protótipo (as demais telas estão em `docs/images/`, com prefixo `admin-` ou `aluno-`):

### Criar Novo Evento (administrador)

![Criar Novo Evento](images/admin-novo-evento.png)

### Gestão de Inscrições (administrador)

![Gestão de Inscrições](images/admin-gestao-inscricoes.png)

### Catálogo de Eventos (aluno)

![Catálogo de Eventos](images/aluno-catalogo-eventos.png)

### Descrição do Evento (aluno)

![Descrição do Evento](images/aluno-descricao-evento.png)
