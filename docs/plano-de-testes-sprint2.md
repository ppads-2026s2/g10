# Plano de Testes Manuais — Sprint 2

Roteiro pra validar, na tela (`http://localhost:8080`), que o cadastro e o gerenciamento de conflito estão funcionando de ponta a ponta.

---

## 1. Fluxo básico (cadastro em cadeia)

| # | Ação | Onde | Resultado esperado |
|---|---|---|---|
| 1.1 | Criar Campus "Campus Higienópolis" | aba Campus | Aparece na lista |
| 1.2 | Criar Prédio "Prédio 31" vinculado a esse Campus | aba Prédios | Aparece na lista, mostrando o nome do campus |
| 1.3 | Criar Espaço "Auditório Ruy Barbosa", tipo **Físico**, vinculado ao Prédio 31, capacidade 150 | aba Espaços | Aparece na lista com status "Ativo" |
| 1.4 | Criar Espaço "Sala Teams", tipo **Online**, plataforma "Teams" | aba Espaços | Aparece na lista, sem prédio |
| 1.5 | Criar Evento "Semana da FCI", 20/10/2026 a 24/10/2026 | aba Eventos | Aparece com status "ABERTO" |

Se todos os passos acima funcionarem, o cadastro básico está OK.

---

## 2. Testes de conflito de horário/espaço (o mais importante)

Selecione o evento "Semana da FCI" na aba Sessões antes de cada teste.

| # | Cenário | Sessão A (já existente) | Sessão B (tentar criar) | Resultado esperado |
|---|---|---|---|---|
| 2.1 | **Conflito direto** | Auditório, 20/10 14h–16h | Auditório, 20/10 15h–17h (sobrepõe) | ❌ Erro (toast vermelho) mencionando a sessão conflitante |
| 2.2 | **Sessões adjacentes** (não é conflito) | Auditório, 20/10 14h–16h | Auditório, 20/10 16h–18h (começa exatamente quando a outra termina) | ✅ Cria normalmente |
| 2.3 | **Mesmo horário, espaços diferentes** | Auditório, 20/10 14h–16h | Sala Teams, 20/10 14h–16h | ✅ Cria normalmente (espaços diferentes não conflitam) |
| 2.4 | **Espaço online nunca conflita** | Sala Teams, 20/10 14h–16h | Sala Teams, 20/10 14h–16h (idêntico) | ✅ Cria normalmente (online não entra na checagem) |
| 2.5 | **Sessão de vários dias (ex.: hackathon)** | Auditório, 20/10 09h — 21/10 18h | Auditório, 21/10 10h–11h (no meio do período) | ❌ Erro de conflito (mesmo sendo dias "diferentes" no calendário, os *horários* se sobrepõem) |
| 2.6 | **Editar sessão sem conflitar com ela mesma** | Auditório, 20/10 14h–16h | Editar essa mesma sessão pra 14h–16h30 | ✅ Atualiza normalmente (não conflita consigo mesma) |
| 2.7 | **Editar sessão criando conflito com outra** | Duas sessões já existentes no Auditório em horários diferentes | Editar uma delas pra sobrepor a outra | ❌ Erro de conflito |
| 2.8 | **Período inválido** | — | Sessão com hora de fim antes da hora de início | ❌ Erro de validação ("término deve ser depois do início") |

**Como ler o resultado:** toda vez que a API rejeita, você vai ver um toast vermelho no canto superior direito com a mensagem de erro (não é uma tela travada nem erro genérico) — é a prova de que a regra de negócio está protegendo o sistema.

---

## 3. Teste do status "Ocupado" (calculado em tempo real)

1. Crie uma sessão no Auditório com o horário de **início uns 2 minutos no passado** e fim uns 30 minutos no futuro (ou seja, "acontecendo agora").
2. Vá na aba Espaços e dê refresh na página (F5).
3. **Resultado esperado:** o Auditório aparece com o badge **"OCUPADO"** (amarelo), mesmo sem ninguém ter mudado o status manualmente — é calculado com base no horário atual comparado com as sessões cadastradas.
4. Espere o horário de fim passar, dê F5 de novo — o badge deve voltar pra **"ATIVO"**.

---

## 4. Teste da regra de exclusão/cancelamento de Evento

| # | Cenário | Preparação | Ação | Resultado esperado |
|---|---|---|---|---|
| 4.1 | **Evento sem sessão** | Criar um evento novo, sem cadastrar nenhuma sessão nele | Excluir | ✅ Excluído direto (sem pedir motivo) |
| 4.2 | **Evento com sessão, ainda não começou** | Evento com pelo menos 1 sessão futura | Excluir | Aparece um prompt pedindo o motivo do cancelamento; ao preencher, ✅ o evento vira "CANCELADO" (não some da lista, mostra o ícone ℹ️ com o motivo) |
| 4.3 | **Evento com sessão já em andamento/concluída** | Evento com uma sessão cujo horário de início já passou | Excluir | ❌ Bloqueado — mensagem explicando que o evento já começou |

---

## 5. Checklist rápido antes da apresentação

- [ ] Todos os 5 cenários da seção 2 testados e com o resultado esperado
- [ ] Status "Ocupado" confirmado visualmente (seção 3)
- [ ] Os 3 cenários de exclusão de evento testados (seção 4)
- [ ] Aplicação hospedada no Render "acordada" (acessar a URL uns minutos antes)
- [ ] Print ou GIF de pelo menos um teste de conflito rejeitado, pra mostrar na apresentação se quiser
