# Plano de entrega — SPRINT3

Este guia leva o repositório do grupo (`ppads-2026s2/g10`) ao estado final da Sprint 3:

- a branch `SPRINT3` com o código da sprint;
- a `main` consertada (sem a pasta `save-main`) e atualizada com o projeto;
- o site no Render rodando a Sprint 3;
- a tag `SPRINT3` no commit final.

Todos os comandos são no PowerShell, a partir da **raiz do projeto** (`C:\Dev\g10`).

> Os pushes usam `refs/heads/...` e `refs/tags/...` porque existem uma branch e uma tag com o mesmo nome (`SPRINT3`). Com o nome curto, o Git não sabe qual das duas você quer.

---

## 0. Como o repositório está hoje

| Onde | Situação |
|---|---|
| `main` | Tem um commit "inscrições" que criou a pasta `save-main` com uma tentativa paralela da Sprint 3 |
| `SPRINT2` | O projeto de verdade, até a Sprint 2 |
| `SPRINT3` (no GitHub) | Dois commits da tentativa paralela, feitos em cima da `main` |
| tag `SPRINT3` | Aponta para o commit "inscrições", ou seja, para a tentativa paralela |
| `SPRINT3` (no seu computador) | Criada a partir da `SPRINT2`, com a Sprint 3 nova (ainda sem commits) |

Para conferir antes de mexer:

```powershell
git fetch origin --prune --tags --force
git log --oneline -5 origin/main
git log --oneline origin/SPRINT2..origin/main
git log --oneline origin/main..origin/SPRINT3
```

O segundo comando lista o que a `main` tem e a `SPRINT2` não tem. É isso que o passo 3 desfaz.

---

## 1. Commits da Sprint 3 (branch local `SPRINT3`)

```powershell
git switch SPRINT3

git add backend/pom.xml backend/src/main/resources/application.yml backend/src/main/java/br/edu/mackenzie/auditoriointeligente/AuditorioInteligenteApplication.java backend/src/main/java/br/edu/mackenzie/auditoriointeligente/config
git commit -m "Configura segurança, JWT, e-mail e fuso horário de São Paulo"

git add backend/src/main/resources/db/migration/V3__usuarios_e_inscricoes.sql
git commit -m "Cria tabelas de usuários, inscrições e notificações (V3)"

git add backend/src/main/java/br/edu/mackenzie/auditoriointeligente/security backend/src/main/java/br/edu/mackenzie/auditoriointeligente/model/Usuario.java backend/src/main/java/br/edu/mackenzie/auditoriointeligente/model/PapelUsuario.java backend/src/main/java/br/edu/mackenzie/auditoriointeligente/service/UsuarioService.java backend/src/main/java/br/edu/mackenzie/auditoriointeligente/controller/AuthController.java backend/src/main/java/br/edu/mackenzie/auditoriointeligente/controller/UsuarioController.java
git commit -m "Adiciona login com senha e Microsoft e permissões por papel"

git add backend/src/main/java backend/src/test
git commit -m "Implementa inscrições por sessão, fila de espera, sessões concomitantes, extras e notificações"

git add backend/src/main/resources/static
git commit -m "Adiciona telas de login, catálogo, minhas inscrições, dashboard, porta do evento e demonstração de concorrência"

git add docs README.md
git commit -m "Atualiza modelo de domínio, diagrama de classes e guias da Sprint 3"
```

Confira:

```powershell
git status
git log --oneline -8
```

O `git status` deve mostrar só a pasta `.vscode/` como não rastreada. Não use `git add .`, que levaria essa pasta junto.

---

## 2. Substituir a `SPRINT3` do GitHub (guardando a antiga)

Primeiro, uma cópia da tentativa paralela numa branch própria, para nada se perder:

```powershell
git push origin refs/remotes/origin/SPRINT3:refs/heads/SPRINT3-tentativa-antiga
```

Depois, a `SPRINT3` do GitHub passa a ser a sua. É preciso forçar, porque as duas versões não têm o mesmo histórico. O `--force-with-lease` só sobrescreve se a branch do GitHub ainda for a que você viu no passo 0:

```powershell
git push --force-with-lease=refs/heads/SPRINT3:refs/remotes/origin/SPRINT3 origin refs/heads/SPRINT3:refs/heads/SPRINT3
git branch --set-upstream-to=origin/SPRINT3 SPRINT3
```

Se o GitHub recusar com *protected branch*, alguém mexeu nas regras da branch. Me mande a mensagem.

---

## 3. Consertar a `main` (sem reescrever histórico)

```powershell
git switch main
git pull
git revert --no-edit origin/SPRINT2..origin/main
```

O `revert` cria um commit novo que desfaz o commit "inscrições" (a pasta `save-main` some). O histórico continua mostrando o que aconteceu, e não é preciso forçar nada.

Depois, traga a Sprint 3 para a `main`:

```powershell
git merge --no-edit SPRINT3
dir
git push origin refs/heads/main:refs/heads/main
```

O `dir` deve mostrar `backend`, `docs` e `README.md`, e **não** `save-main`.

- **Se o `revert` reclamar de *merge commit*:** a `main` tem um merge no meio. Pare e me mande a saída de `git log --oneline --graph -10 origin/main`.
- **Se o `merge` parar com conflito:** rode `git merge --abort` e me mande a saída de `git status`.

---

## 4. Site no Render

Antes de publicar, no painel do Render (serviço **auditorio-inteligente** → **Environment**), adicione:

| Variável | Valor |
|---|---|
| `JWT_SECRET` | Um valor aleatório (gerador no item 2 do `configuracao-sprint3.md`) |
| `APP_URL` | `https://auditorio-inteligente.onrender.com` |

Salve. Depois publique:

```powershell
git switch SPRINT3
git push deploy refs/heads/SPRINT3:refs/heads/main
```

O Render começa o deploy sozinho (aba **Events** ou **Deploys**). Leva uns 3 a 5 minutos. Quando aparecer **Live**, abra o site e entre com a conta de organizador.

O banco é o mesmo Supabase. A migração `V3` já foi aplicada quando o sistema rodou localmente, então o Render só confere e segue.

---

## 5. Contas de organizador

A `V3` criou contas de organizador para os 5 integrantes, todas com a senha inicial `Organizador@2026`, que está escrita no repositório. No site publicado:

1. Troque a senha da sua conta (botão **Trocar senha**).
2. Para as outras contas `@auditorio.local`, rode no **SQL Editor** do Supabase, trocando a senha por uma aleatória que ninguém conhece:

   ```sql
   update usuario
      set senha_hash = '$2a$10$' || substr(md5(random()::text) || md5(random()::text), 1, 53)
    where email like '%@auditorio.local'
      and email <> 'henrique.storai@auditorio.local';
   ```

   O valor gerado não corresponde a nenhuma senha, então essas contas deixam de entrar.
3. Se o professor for testar como organizador: entre no site, crie uma conta para ele com uma senha sua e, na aba **Usuários**, mude o papel dela para **Organizador**. Mande o login na entrega.

---

## 6. Vídeo

Roteiro em `docs/roteiro-video-sprint3.md`.

---

## 7. Tag `SPRINT3`

A tag `SPRINT3` que existe hoje aponta para a tentativa paralela. Depois do último commit (inclusive ajustes que surgirem na gravação do vídeo), apague a tag antiga e crie a nova:

```powershell
git switch SPRINT3
git pull
git tag -d SPRINT3
git push origin :refs/tags/SPRINT3
git tag -a SPRINT3 -m "Entrega Sprint 3 - inscrições, fila de espera, autenticação e gestão"
git push origin refs/tags/SPRINT3
```

Confira em **Tags** no GitHub: a `SPRINT3` deve apontar para o último commit da branch `SPRINT3`. Se houver uma **Release** ligada à tag antiga, ela vira rascunho. Apague ou edite essa release em **Releases**.

Se a `main` deve terminar igual à `SPRINT3`, repita o merge do passo 3 depois de qualquer commit novo.

---

## 8. Checklist final

- [ ] `mvn test` passa (e `mvn verify`, com o Docker aberto)
- [ ] Branch `SPRINT3` no GitHub com a Sprint 3, e a antiga guardada em `SPRINT3-tentativa-antiga`
- [ ] `main` sem `save-main` e com o projeto
- [ ] Render com `JWT_SECRET` e `APP_URL`, rodando a Sprint 3 (Live)
- [ ] Senhas padrão de organizador desativadas
- [ ] Vídeo gravado, com acesso liberado para o professor
- [ ] Tag `SPRINT3` no commit final
- [ ] Entregas: URL da tag, URL do site e URL do vídeo
