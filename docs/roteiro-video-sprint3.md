# Roteiro — Vídeo de demonstração da Sprint 3

**Duração alvo:** 6 a 8 minutos
**O que a tarefa pede:** aplicação implantada, dados persistidos em banco, e demonstração de **conflitos de tentativa de inscrição em sessões concomitantes** e de **filas**.
**Tudo no site publicado** (`https://auditorio-inteligente.onrender.com`), não no `localhost`. É isso que prova a implantação.

---

## Antes de gravar

1. **Acorde o site.** Abra a URL 2 minutos antes. No plano grátis, o primeiro acesso demora uns 50 segundos.
2. **Prepare os dados**, entrando como organizador. Use datas de amanhã, para as sessões estarem abertas:

   | Sessão | Horário | Vagas | Para quê |
   |---|---|---|---|
   | **Disputa** | amanhã, 14h–16h | **3** | 10 alunos disputando 3 vagas ao mesmo tempo, e a fila |
   | **Paralela** | amanhã, 15h–17h | 10 | Mesmo horário da Disputa: conflito de sessões concomitantes |
   | **Manhã** | amanhã, 9h–11h | 10 | Horário diferente: mostra que sem sobreposição a inscrição passa |

   Coloque as três num evento só, por exemplo "Semana da Computação", com espaços diferentes. Se estiverem no mesmo espaço, o conflito de horário da Sprint 2 bloqueia a Disputa e a Paralela.
3. **Janelas abertas**, lado a lado se der:
   - **Janela A:** o sistema logado como organizador, na aba **Dashboard**.
   - **Janela B:** `https://auditorio-inteligente.onrender.com/demo-concorrencia.html`
   - **Janela C (anônima):** a tela de login, para criar um aluno "de verdade".
   - **Supabase:** a tabela `inscricao` aberta no **Table Editor**.
4. **Teste uma vez antes**, sem gravar. Depois disso, as sessões já terão inscritos. Crie sessões novas (ex.: "Disputa 2") para a gravação valer.

---

## 0:00 – 0:40 | Abertura

**[Tela: site publicado, tela de login]**

> "Este é o Auditório Inteligente, Sprint 3. O sistema está publicado no Render, neste endereço, e os dados ficam num banco PostgreSQL no Supabase. Nesta sprint, o aluno encontra as atividades e reserva a vaga: login, catálogo com filtros, inscrição e cancelamento, controle de vagas, fila de espera com promoção automática, e a gestão das inscrições pelo organizador."

---

## 0:40 – 1:50 | Aluno se inscreve (fluxo normal)

**[Janela C: criar conta]**

1. **Criar conta** com um aluno, por exemplo "Maria".
2. **Catálogo:** mostre os filtros (evento, data, busca) e a vaga restante em cada sessão.
3. Inscreva a Maria na **Manhã**. Aparece "Inscrição confirmada!".
4. Tente inscrever de novo. Aparece o aviso de duplicidade.

> "Cada pessoa só pode ter uma inscrição ativa por sessão. Isso é checado no código e também por um índice único no banco."

---

## 1:50 – 3:30 | Disputa pela mesma vaga, ao mesmo tempo (concorrência e fila)

**[Janela B: página de demonstração]**

> "Agora o caso difícil: muitos alunos tentando a mesma vaga ao mesmo tempo. Esta página cria 10 alunos e dispara as 10 inscrições no mesmo instante, como se todos clicassem juntos."

1. **Criar alunos** com 10.
2. Escolha a **Disputa** (3 vagas) e clique **Disparar inscrições simultâneas**.
3. Mostre o resultado: **3 confirmadas, 7 na fila**, posições 1 a 7, sem repetição.

> "Mesmo com os 10 pedidos chegando juntos, nunca entram mais confirmados do que vagas. Antes de contar as vagas, o sistema trava a linha da sessão no banco (`SELECT ... FOR UPDATE`). Os pedidos passam um de cada vez: os três primeiros pegam as vagas e os outros entram na fila, na ordem de chegada."

4. **[Supabase]** Mostre na tabela `inscricao`: 3 `CONFIRMADA` e 7 `EM_ESPERA` para essa sessão. *"Os dados estão persistidos no banco."*

---

## 3:30 – 4:40 | Sessões concomitantes

**[Janela C: a Maria]**

1. Inscreva a Maria na **Paralela** (15h–17h). Funciona, porque ela só tem a Manhã.
2. Tente inscrever a Maria na **Disputa** (14h–16h). Mesmo com a sessão lotada, ela não vai para a fila: é **recusada** com *"Você já está inscrito(a) em "Paralela"..., que acontece no mesmo horário desta sessão."*

> "Um aluno não pode estar em duas sessões que acontecem ao mesmo tempo, nem na fila de uma delas, porque quem está na fila pode ser promovido a qualquer momento."

**[Janela B: seção 3 da página de demonstração]**

3. Escolha **Disputa** e **Paralela** e clique **Disparar as duas ao mesmo tempo**.
4. Mostre: **uma aceita, a outra recusada.**

> "Aqui é o mesmo aluno pedindo as duas sessões no mesmo instante, como se tivesse duas abas abertas. Enquanto um pedido checa o horário, a conta do aluno fica travada. Por isso só um dos dois passa."

---

## 4:40 – 6:00 | Fila de espera com promoção automática

**[Janela A: organizador]**

1. **Dashboard:** a Disputa aparece com 3/3 confirmadas e 7 na fila.
2. Clique em **Inscritos** da Disputa. Mostre as 3 confirmadas e a fila com as posições.
3. **Cancele** uma inscrição confirmada.
4. Mostre: o **1º da fila virou Confirmada** sozinho, e os outros subiram uma posição.

> "Quando uma vaga abre, por cancelamento ou porque o organizador aumentou as vagas, o primeiro da fila é confirmado automaticamente e recebe uma notificação no sistema e por e-mail."

5. *(Opcional)* Edite a Disputa e aumente as vagas de 3 para 5. Mais dois saem da fila.
6. *(Opcional)* Entre como o aluno promovido. O e-mail dele aparece em **Usuários**, e a senha é `demo1234`. Mostre o sininho com "Você conseguiu uma vaga!".

---

## 6:00 – 6:50 | Minhas inscrições e porta do evento

1. **[Janela C: Maria] Minhas inscrições:** as abas Inscrito, Atual, Já participei e Canceladas.
2. *(Se tiver uma sessão em andamento)* **Porta do evento**, como assistente: registrar um extra quando sobra vaga, e "Sala lotada" quando não sobra.

---

## 6:50 – 7:20 | Encerramento

> "Resumindo: o sistema está publicado e grava tudo no PostgreSQL. As vagas nunca estouram, mesmo com pedidos simultâneos. A fila anda sozinha, por ordem de chegada. E ninguém fica inscrito em duas sessões no mesmo horário. Obrigado!"

---

## Depois de gravar

- Suba no **YouTube como "Não listado"**, ou no **Google Drive**. No Drive, use **Compartilhar → Qualquer pessoa com o link → Leitor**.
- Abra o link numa **janela anônima** para conferir que abre sem login.
- Entregue na tarefa: **URL do site** e **URL do vídeo**.
