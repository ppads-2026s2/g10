# Plano de commits — SPRINT2

O professor exigiu que **todos os 5 membros do grupo tenham commits registrados em seu próprio nome** nesta entrega. Este documento organiza quem commita o quê, para que a exigência seja cumprida de forma real (cada pessoa efetivamente revisando/editando o que assina), não artificial.

## 1. Pré-requisito: cada pessoa precisa commitar com sua própria identidade Git

Antes de mais nada, cada integrante confirma sua config local:

```bash
git config user.name "Nome Completo"
git config user.email "email-associado-ao-github@exemplo.com"
```

> O e-mail precisa ser o mesmo cadastrado na conta GitHub de cada um (ou um e-mail secundário verificado), senão o commit aparece como "não vinculado a um usuário" no histórico do GitHub.

## 2. Divisão de commits para esta entrega

| Pessoa | Responsabilidade nesta entrega | O que commita |
|---|---|---|
| **Você (responsável pelo banco de dados)** | Modelagem de dados + migração | `backend/src/main/resources/db/migration/V1__schema_inicial.sql` |
| **Você** | Documentação de arquitetura | `docs/arquitetura.md`, `docs/modelo-dominio.md` (correção) |
| **Gabriel Anthia** (Java + Spring Boot) | Entidades e regra de conflito | `backend/src/main/java/.../model/*.java`, `SessaoService.java`, `ConflitoDeHorarioException.java`, testes (`SessaoServiceTest.java`, `SessaoRepositoryIT.java`) |
| **Gabriel Anthia** | Camada REST | Controllers (`CampusController`, `PredioController`, `EspacoController`, `EventoController`, `SessaoController`), DTOs, `ApiExceptionHandler` |
| **Membro do frontend #1** | Spec funcional | `docs/spec-tela-gestao-de-eventos.md` (revisar/ajustar e commitar após validar com o time) |
| **Membro do frontend #2 e #3** | Protótipo Figma | Atualização das telas de Gestão de Eventos no Figma + qualquer export/print anexado ao repositório (ex.: `docs/prints-figma/`) |

> Se algum membro do frontend não tiver nada de código para commitar ainda (porque o Figma não gera commit git), o commit dele pode ser sobre a documentação — ex.: revisar e commitar a spec da tela, adicionar um link/print do protótipo Figma em `docs/`, ou atualizar o `README.md` do repositório com o estado atual do projeto. O importante é que seja uma contribuição real, não um commit vazio.

## 3. Como cada um commita sem sobrescrever o trabalho dos outros

Recomendação simples (evita conflitos de merge para um grupo pequeno):

```bash
git pull origin main          # ou a branch principal do grupo
# ... editar/adicionar seus arquivos ...
git add <apenas os arquivos que você editou>
git commit -m "docs: adiciona spec da tela de Gestão de Eventos"
git push origin main
```

Cada pessoa faz isso na sua vez (ou em paralelo, se estiverem tocando arquivos diferentes — que é o caso aqui, já que a divisão acima evita sobreposição de arquivos entre pessoas).

## 4. Depois que todos commitaram

Só então criar a tag `SPRINT2`, para que ela aponte para um commit que já inclui as contribuições de todo mundo:

```bash
git tag -a SPRINT2 -m "Entrega Sprint 2 - cadastro de espacos/eventos/sessoes com gerenciamento de conflito"
git push origin SPRINT2
```

Ou, se preferirem pela interface do GitHub (como fizeram na SPRINT1): criar uma Release apontando para o commit mais recente da `main`, com uma nova tag `SPRINT2`.

## 5. Checklist final antes de entregar a URL

- [ ] Todos os 5 membros aparecem na aba **Insights → Contributors** ou no histórico de commits do repositório
- [ ] `docs/arquitetura.md`, `docs/modelo-dominio.md`, `docs/spec-tela-gestao-de-eventos.md` estão no repositório
- [ ] Código do backend (`backend/`) está no repositório, incluindo `pom.xml`
- [ ] Tag `SPRINT2` criada e apontando para o commit final
- [ ] URL da tag/release copiada e entregue na tarefa
