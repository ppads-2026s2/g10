# Plano de Testes — Sprint 3 (inscrições)

Roteiro para validar na tela as funcionalidades da Sprint 3. Para cada cenário, anote o resultado na coluna "OK?" e guarde um print dos principais em `docs/images/` (servem de evidência na apresentação).

## 0. Preparação

- **Várias pessoas ao mesmo tempo:** o login fica guardado por navegador. Para testar com dois ou três usuários ao mesmo tempo, use uma **janela anônima** para cada um (ou navegadores diferentes: Chrome, Edge, Firefox).
- **Contas:** entre como organizador (`<nome>.<sobrenome>@auditorio.local`, senha inicial `Organizador@2026`) e crie pelo menos **três participantes** em "Criar conta" (ex.: aluno1@teste.com, aluno2@teste.com, aluno3@teste.com).
- **Dados de teste** (como organizador): um evento "Teste Sprint 3" que vai de hoje até daqui a 1 semana, com estas sessões:

| Sessão | Quando | Vagas | Para quê |
|---|---|---|---|
| **Pequena** | amanhã, 14h–16h | **1** | fila de espera |
| **Paralela** | amanhã, 15h–17h | 10 | sessões concomitantes (mesmo horário da Pequena) |
| **Média** | amanhã, 9h–11h | 3 | inscrição comum e filtros |
| **Online** | depois de amanhã, 10h–11h, num espaço Online | 50 | filtro de formato |
| **Agora** | hoje, começando **5 minutos atrás** e terminando daqui a 2 horas | **2** | porta do evento (extras) |

---

## 1. Autenticação e permissões

| # | Ação | Resultado esperado | OK? |
|---|---|---|---|
| 1.1 | Entrar com senha errada | Aviso vermelho "E-mail ou senha inválidos." e continua na tela de login | |
| 1.2 | Criar conta com um e-mail que já existe | Aviso "Já existe uma conta com o e-mail ..." | |
| 1.3 | Criar conta nova | Entra direto como **Participante**, com as abas Catálogo, Minhas inscrições e Notificações | |
| 1.4 | Entrar como organizador | Abas Dashboard, cadastros (Campus...Sessões), Usuários, Porta do evento etc. | |
| 1.5 | Organizador troca a própria senha (botão "Trocar senha") | "Senha alterada." Sair e entrar com a senha nova funciona | |
| 1.6 | Organizador muda o papel de um participante para **Assistente** (aba Usuários). O participante recarrega a página (F5) | O participante passa a ver a aba **Porta do evento** | |
| 1.7 | Organizador tenta mudar o **próprio** papel | O próprio papel aparece travado (não editável) | |
| 1.8 | Participante tenta acessar a API de cadastro direto, colando no navegador `.../api/campi` | Erro 401/403 (a API bloqueia; esconder a aba não é a única proteção) | |
| 1.9 | (Se configurado) **Entrar com Microsoft** | Volta logado como participante; na aba Usuários aparece "Microsoft" na coluna Login | |

## 2. Catálogo e filtros

| # | Ação | Resultado esperado | OK? |
|---|---|---|---|
| 2.1 | Abrir o Catálogo como participante | Aparecem Pequena, Média e Online. **Agora não aparece**, porque já começou | |
| 2.2 | Filtrar por **Evento** | Só sessões daquele evento | |
| 2.3 | Filtrar por **Formato = Online** | Só a sessão Online | |
| 2.4 | Filtrar por **datas** (De/Até = amanhã) | Só Pequena e Média | |
| 2.5 | **Buscar** por parte do título ou nome do palestrante | Só as sessões que batem | |
| 2.6 | Marcar **Só com vagas** depois de lotar a Pequena (cenário 4.1) | A Pequena some da lista | |
| 2.7 | Evento **cancelado** (cenário 6.1) | As sessões dele somem do catálogo | |

## 3. Inscrição, capacidade e duplicidade

| # | Ação | Resultado esperado | OK? |
|---|---|---|---|
| 3.1 | aluno1 se inscreve na **Média** | "Inscrição confirmada!" O cartão mostra "Confirmada" e a vaga diminui (2 de 3) | |
| 3.2 | aluno1 tenta se inscrever **de novo** na Média (ex.: duas abas abertas) | Aviso "Você já está inscrito(a) nesta sessão." Nunca aparecem duas inscrições | |
| 3.3 | aluno1 cancela e se inscreve de novo | Funciona: cancelar libera para se inscrever outra vez | |
| 3.4 | Organizador tenta **reduzir as vagas** da Média para um número menor que o de confirmados | Erro "Não é possível reduzir para X vagas: a sessão já tem Y inscrições confirmadas." | |
| 3.5 | Organizador tenta **excluir** a Média com inscritos | Erro pedindo para cancelar as inscrições antes | |
| 3.6 | aluno1, confirmado na **Pequena** (14h–16h), tenta a **Paralela** (15h–17h) | Aviso "Você já está inscrito(a) em "Pequena"..., que acontece no mesmo horário desta sessão." Nada é criado | |
| 3.7 | aluno2, **na fila** da Pequena, tenta a Paralela | Mesmo bloqueio ("Você está na fila de espera de ..."): quem está na fila pode ser promovido a qualquer momento | |
| 3.8 | aluno1 cancela a Pequena e tenta a Paralela de novo | Inscrição confirmada | |

## 4. Fila de espera e promoção automática

| # | Ação | Resultado esperado | OK? |
|---|---|---|---|
| 4.1 | aluno1 se inscreve na **Pequena** (1 vaga) | Confirmada. O cartão passa a mostrar "Lotada" | |
| 4.2 | aluno2 tenta a Pequena | Botão "Entrar na fila de espera". Aviso amarelo: fila de espera, **posição 1** | |
| 4.3 | aluno3 tenta a Pequena | Fila de espera, **posição 2** | |
| 4.4 | aluno1 **cancela** a inscrição | aluno2 vira **Confirmada** sozinho. aluno3 sobe para a posição 1 | |
| 4.5 | aluno2 abre o sistema | O sininho mostra **1**. Em Notificações: "Você conseguiu uma vaga!" | |
| 4.6 | (Se o Brevo estiver configurado) caixa de e-mail do aluno2 | Chegou o e-mail com o mesmo aviso (olhe no spam) | |
| 4.7 | Organizador **aumenta** as vagas da Pequena de 1 para 2 | aluno3 é promovido na hora e também recebe a notificação | |

## 5. Minhas inscrições

| # | Ação | Resultado esperado | OK? |
|---|---|---|---|
| 5.1 | aluno abre **Minhas inscrições → Inscrito** | Sessões futuras, confirmadas e na fila, com a posição | |
| 5.2 | Aba **Atual** (com uma sessão em andamento em que ele esteja confirmado) | A sessão aparece aqui enquanto acontece | |
| 5.3 | Aba **Já participei** | Sessões que já terminaram em que ele estava confirmado | |
| 5.4 | Aba **Canceladas** | As que ele cancelou ou que foram canceladas pela organização | |
| 5.5 | Tentar cancelar uma sessão que **já começou** | Não aparece o botão Cancelar (e a API recusa se tentarem) | |

## 6. Gestão do organizador

| # | Ação | Resultado esperado | OK? |
|---|---|---|---|
| 6.1 | **Dashboard** | Para cada evento: confirmadas/vagas, % de ocupação, extras, fila e canceladas, e o detalhe por sessão | |
| 6.2 | Clicar em **Inscritos** de uma sessão e filtrar por status | Lista com nome, e-mail, situação (posição na fila) e data | |
| 6.3 | **Cancelar** a inscrição de alguém pela lista | A pessoa recebe a notificação "Sua inscrição foi cancelada pela organização" e a fila anda | |
| 6.4 | **Cancelar o evento** inteiro (aba Eventos, informando o motivo) | Todas as inscrições ativas viram "Cancelada" e cada inscrito recebe a notificação com o motivo | |

## 7. Porta do evento (assistente) — testar no celular

| # | Ação | Resultado esperado | OK? |
|---|---|---|---|
| 7.1 | Assistente abre **Porta do evento** | Lista as sessões de hoje. A **Agora** mostra "Em andamento — 2 vaga(s) livre(s)" e o formulário | |
| 7.2 | Registrar extra com o **e-mail de quem tem conta** (sem nome) | "... registrado(a) como extra." A vaga cai para 1 | |
| 7.3 | Registrar extra com e-mail **sem conta** e **sem nome** | Aviso pedindo o nome | |
| 7.4 | Registrar com nome e e-mail sem conta | Registrado. A sala fica **lotada** | |
| 7.5 | Tentar registrar mais alguém | O formulário some e aparece "**Sala lotada**" | |
| 7.6 | Sessão que ainda não começou | Mostra "Ainda não começou" e não deixa registrar | |
| 7.7 | Dashboard do organizador | A coluna **Extras** da sessão Agora mostra 2. Na lista de inscritos: "Confirmada (extra) — registrado por ..." | |

## 8. Testes automatizados

| Comando | O que roda | Precisa de |
|---|---|---|
| `mvn test` | Testes de unidade: conflito de horário, regras de inscrição (inclusive sessões concomitantes) (`InscricaoServiceTest`), contas (`UsuarioServiceTest`) | Nada |
| `mvn verify` | Também os testes com Postgres real: conflito no banco (`SessaoRepositoryIT`) e **10 pessoas disputando 3 vagas ao mesmo tempo** (`InscricaoConcorrenciaIT`) | **Docker Desktop aberto** |
