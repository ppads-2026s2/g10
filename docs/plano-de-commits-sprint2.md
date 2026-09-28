# Plano de commits — SPRINT2

O professor exige que **todos os 5 membros do grupo tenham commits registrados em seu próprio nome** nesta entrega. Este documento explica como cada um configura o ambiente, o que cada um commita e como enviar sem atrapalhar o trabalho dos outros.

> **Estado atual:** o backend completo (código, testes, migrações, front-end simples e `Dockerfile`) e a documentação já estão na branch `SPRINT2`. Falta cada integrante enviar a sua contribuição e, por último, mover a tag `SPRINT2` para o commit final.

## 1. Preparação (uma vez só)

### 1.1. Instalar o Git

Baixe em https://git-scm.com/downloads/win e instale com as opções padrão. Depois **feche e abra de novo** o VS Code / terminal, para ele enxergar o comando `git`.

Teste:

```powershell
git --version
```

### 1.2. Configurar seu nome e e-mail

```powershell
git config --global user.name "Nome Sobrenome"
git config --global user.email "email-da-sua-conta-github@mackenzista.com.br"
```

> O e-mail **precisa ser o mesmo da sua conta do GitHub** (ou um e-mail secundário verificado nela). Caso contrário, o commit aparece como "não vinculado a um usuário" e não conta como seu.

### 1.3. Clonar o repositório e entrar na branch `SPRINT2`

Clone em uma pasta **fora** de qualquer outro projeto e **fora do OneDrive** (caminhos com acento e sincronização em nuvem já causaram erro de build neste projeto):

```powershell
cd C:\Dev
git clone https://github.com/ppads-2026s2/g10.git
cd g10
git switch -c SPRINT2 origin/SPRINT2
```

Confira que está na branch certa:

```powershell
git branch
```

Deve aparecer `* SPRINT2`.

> **Por que não `git checkout SPRINT2`?** Existe uma *tag* com o mesmo nome da branch. O `git checkout SPRINT2` pega a tag e deixa você em modo "detached HEAD" (sem branch). O comando acima cria a branch local ligada à branch remota corretamente.

### 1.4. Login no GitHub

Na primeira vez que o Git precisar acessar o GitHub, abre uma janela pedindo login — autorize pelo navegador. Se em vez disso ele pedir **senha no terminal**, a senha normal da conta **não funciona**: gere um *Personal Access Token* em GitHub → Settings → Developer settings → Personal access tokens → Tokens (classic) → Generate new token, marque a permissão `repo` e use o token (`ghp_...`) no lugar da senha.

## 2. Enviando uma contribuição

Sempre nesta ordem:

```powershell
# 1. Traz o que os outros já enviaram
git pull

# 2. Edite/adicione SOMENTE os seus arquivos

# 3. Adicione apenas o que você mexeu (evite "git add ." para não levar arquivos de outros)
git add caminho/do/arquivo

# 4. Commit com uma mensagem que explique o que foi feito
git commit -m "docs: adiciona prints do protótipo da tela de Gestão de Eventos"

# 5. Envie para a branch SPRINT2
git push origin refs/heads/SPRINT2:refs/heads/SPRINT2
```

> **Por que o push é tão comprido?** Pelo mesmo motivo do item 1.3: como existe uma tag chamada `SPRINT2`, o comando curto `git push origin SPRINT2` falha com `src refspec SPRINT2 matches more than one`. O `refs/heads/...` diz explicitamente que é a branch.

### Se o push for rejeitado

Se aparecer algo como `rejected ... (fetch first)`, é porque outra pessoa enviou um commit antes de você. Resolva assim:

```powershell
git pull --rebase
git push origin refs/heads/SPRINT2:refs/heads/SPRINT2
```

## 3. O que cada um commita

O professor olha o **conteúdo** dos commits, não só a quantidade. Cada commit deve ser uma contribuição real de quem assina.

| Pessoa | Responsabilidade | Sugestões do que commitar |
|---|---|---|
| **Henrique** (banco de dados, arquitetura e integração) | Migrações, documentação, backend e front-end simples | ✅ Já enviado: `backend/`, `docs/`, `README.md` |
| **Gabriel Anthia** (Java + Spring Boot) | Revisão e testes do backend | Rodar `mvn test` localmente e adicionar um teste unitário para a regra "a sessão precisa estar dentro do período do evento" (ainda sem cobertura), em `backend/src/test/java/.../service/SessaoServiceTest.java` |
| **André Contarelli Lima** (Frontend) | Implementação e integração da interface web (Figma → código) | ✅ Já enviado: `backend/src/main/resources/static/` (reformulação da Gestão Admin no padrão Mackenzie) |
| **Membro do frontend #2** | Protótipo Figma | Exportar as telas atualizadas de Gestão de Eventos e adicionar em `docs/images/` (com link para o Figma no `README.md` ou na spec) |
| **Membro do frontend #3** | Evidências de teste | Rodar os cenários de `docs/plano-de-testes-sprint2.md` e anexar prints dos resultados (principalmente os conflitos rejeitados) em `docs/images/`, marcando o resultado de cada cenário no próprio plano |

> Como cada pessoa mexe em arquivos diferentes, dá para trabalhar em paralelo sem conflito — só não esqueça o `git pull` antes de começar.

## 4. Depois que todos commitaram: mover a tag `SPRINT2`

A tag `SPRINT2` já existe, mas aponta para um commit antigo (06/09, só com a documentação de casos de uso — o mesmo commit da tag `SPRINT1`). Ela precisa ser movida para o commit final da entrega. **Só uma pessoa faz isso, depois do último commit de todos:**

```powershell
git switch SPRINT2
git pull
git tag -f -a SPRINT2 -m "Entrega Sprint 2 - cadastro de espaços, eventos e sessões com gerenciamento de conflito"
git push origin refs/tags/SPRINT2 --force
```

> O `--force` aqui atualiza **somente a tag**, não mexe em nenhuma branch. **Não mexa na tag `SPRINT1`** — ela é a marca da entrega anterior.

## 5. Checklist final antes de entregar a URL

- [ ] Todos os 5 membros aparecem no histórico de commits da branch `SPRINT2` (ou em **Insights → Contributors**)
- [ ] `docs/arquitetura.md`, `docs/modelo-dominio.md`, `docs/spec-tela-gestao-de-eventos.md` e `docs/plano-de-testes-sprint2.md` estão no repositório
- [ ] Código do backend (`backend/`) está no repositório, incluindo `pom.xml` e `Dockerfile`
- [ ] Aplicação publicada no Render e acessível pela URL pública
- [ ] Tag `SPRINT2` movida para o commit final (confira em **Tags** no GitHub)
- [ ] URL da tag entregue na tarefa
