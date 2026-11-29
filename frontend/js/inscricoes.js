// Telas de inscrição. Usa os helpers do app.js (api, toast, badge, escapeHtml, aoAbrirAba).
// A presença (QR Code e lista de chamada) fica em presenca.js.

// ---------- Rótulos e formatação ----------

const ROTULO_TIPO_SESSAO = {
  PALESTRA: "Palestra",
  OFICINA: "Oficina",
  HACKATHON: "Hackathon",
  SEMINARIO: "Seminário",
  WORKSHOP: "Workshop",
  VISITA_TECNICA: "Visita técnica",
  OUTRO: "Outro",
};
const ROTULO_FORMATO = { FISICO: "Presencial", ONLINE: "Online", HIBRIDO: "Híbrido" };
const ROTULO_PAPEL = { ORGANIZADOR: "Organizador", ASSISTENTE: "Assistente", PARTICIPANTE: "Participante" };

function dataBr(iso) {
  if (!iso) return "";
  const [a, m, d] = iso.split("-");
  return `${d}/${m}/${a}`;
}

function hora(h) {
  return h ? h.substring(0, 5) : "";
}

function quandoSessao(s) {
  if (s.dataInicio === s.dataFim) {
    return `${dataBr(s.dataInicio)}, ${hora(s.horaInicio)}–${hora(s.horaFim)}`;
  }
  return `${dataBr(s.dataInicio)} ${hora(s.horaInicio)} → ${dataBr(s.dataFim)} ${hora(s.horaFim)}`;
}

function dataHoraBr(instante) {
  if (!instante) return "";
  return new Date(instante).toLocaleString("pt-BR", { dateStyle: "short", timeStyle: "short" });
}

function badgeInscricao(status, extra, posicao) {
  if (status === "CONFIRMADA") return badge(extra ? "Confirmada (extra)" : "Confirmada", "success");
  if (status === "EM_ESPERA") return badge(posicao ? `Fila de espera — ${posicao}º` : "Fila de espera", "warning");
  return badge("Cancelada", "neutral");
}

function badgePresenca(presente, presenteEm) {
  return presente
    ? badge(`Presente${presenteEm ? " · " + horaDe(presenteEm) : ""}`, "success")
    : badge("Sem presença", "neutral");
}

function horaDe(instante) {
  return new Date(instante).toLocaleTimeString("pt-BR", { hour: "2-digit", minute: "2-digit" });
}

function vazio(texto) {
  return `<p class="vazio">${escapeHtml(texto)}</p>`;
}

// ======================================================================
// CATÁLOGO
// ======================================================================

const formFiltros = document.getElementById("form-filtros");
const catalogoLista = document.getElementById("catalogo-lista");

async function carregarEventosDoFiltro() {
  const eventos = await api("/catalogo/eventos");
  const select = formFiltros.querySelector('[name="eventoId"]');
  const atual = select.value;
  select.innerHTML =
    `<option value="">Todos</option>` +
    eventos.map((e) => `<option value="${e.id}">${escapeHtml(e.titulo)} (${e.sessoesDisponiveis})</option>`).join("");
  select.value = atual;
}

function filtrosComoQuery() {
  const params = new URLSearchParams();
  new FormData(formFiltros).forEach((valor, chave) => {
    if (valor !== "" && chave !== "somenteComVagas") params.append(chave, valor);
  });
  if (formFiltros.querySelector('[name="somenteComVagas"]').checked) params.append("somenteComVagas", "true");
  return params.toString();
}

async function carregarCatalogo() {
  await carregarEventosDoFiltro();
  const sessoes = await api("/catalogo/sessoes?" + filtrosComoQuery());
  if (sessoes.length === 0) {
    catalogoLista.innerHTML = vazio("Nenhuma sessão aberta para inscrição com esses filtros.");
    return;
  }
  catalogoLista.innerHTML = sessoes.map(cartaoSessao).join("");
}

function cartaoSessao(s) {
  let situacaoVagas;
  if (s.lotada) {
    situacaoVagas = badge(s.emEspera > 0 ? `Lotada · ${s.emEspera} na fila` : "Lotada", "danger");
  } else {
    situacaoVagas = badge(`${s.vagasRestantes} de ${s.vagas} vagas`, "success");
  }

  let acao;
  if (s.minhaSituacao) {
    acao = `${badgeInscricao(s.minhaSituacao, false, s.minhaPosicaoFila)}
      <button class="btn btn-ghost btn-sm" data-cancelar="${s.minhaInscricaoId}">Cancelar</button>`;
  } else {
    const rotulo = s.lotada ? "Entrar na fila de espera" : "Inscrever-se";
    acao = `<button class="btn btn-primary btn-sm" data-inscrever="${s.sessaoId}">${rotulo}</button>`;
  }

  const local = [s.espacoNome, ROTULO_FORMATO[s.espacoTipo]].filter(Boolean).join(" · ");
  return `
    <article class="card cartao-sessao">
      <div class="cartao-topo">
        <span class="cartao-evento">${escapeHtml(s.eventoTitulo)}</span>
        <span class="badge badge-neutral">${ROTULO_TIPO_SESSAO[s.tipo] || s.tipo}</span>
      </div>
      <h3>${escapeHtml(s.titulo)}</h3>
      ${s.descricao ? `<p class="cartao-descricao">${escapeHtml(s.descricao)}</p>` : ""}
      <ul class="cartao-info">
        <li><strong>Quando:</strong> ${quandoSessao(s)}</li>
        <li><strong>Onde:</strong> ${escapeHtml(local || "—")}</li>
        ${s.nomePalestrante ? `<li><strong>Palestrante:</strong> ${escapeHtml(s.nomePalestrante)}</li>` : ""}
      </ul>
      <div class="cartao-rodape">
        <span>${situacaoVagas}</span>
        <span class="cartao-acao">${acao}</span>
      </div>
    </article>`;
}

catalogoLista.addEventListener("click", async (e) => {
  const inscrever = e.target.closest("[data-inscrever]");
  const cancelar = e.target.closest("[data-cancelar]");
  try {
    if (inscrever) {
      inscrever.disabled = true; // evita duplo clique
      const resposta = await api("/inscricoes", {
        method: "POST",
        body: JSON.stringify({ sessaoId: Number(inscrever.dataset.inscrever) }),
      });
      toast(resposta.mensagem, resposta.status === "CONFIRMADA" ? "success" : "warning");
      await carregarCatalogo();
    } else if (cancelar) {
      if (!confirm("Cancelar esta inscrição? Sua vaga será liberada para a próxima pessoa da fila.")) return;
      await api(`/inscricoes/${cancelar.dataset.cancelar}`, { method: "DELETE" });
      toast("Inscrição cancelada.");
      await carregarCatalogo();
    }
  } catch (erro) {
    toast(erro.message, "error");
    if (inscrever) inscrever.disabled = false;
  }
});

formFiltros.addEventListener("submit", (e) => {
  e.preventDefault();
  carregarCatalogo().catch((erro) => toast(erro.message, "error"));
});

document.getElementById("btn-limpar-filtros").addEventListener("click", () => {
  formFiltros.reset();
  carregarCatalogo().catch((erro) => toast(erro.message, "error"));
});

aoAbrirAba.catalogo = carregarCatalogo;

// ======================================================================
// MINHAS INSCRIÇÕES
// ======================================================================

const minhasLista = document.getElementById("minhas-lista");
let minhasCache = [];
let minhasAbaAtual = "EM_ANDAMENTO";

const TEXTO_VAZIO_MINHAS = {
  EM_ANDAMENTO: "Nenhuma sessão sua acontecendo agora.",
  FUTURA: "Você não tem inscrições em sessões futuras. Veja o Catálogo!",
  ENCERRADA: "Você ainda não tem presença registrada em nenhuma sessão encerrada.",
  SEM_PRESENCA: "Nenhuma sessão encerrada sem presença.",
  CANCELADAS: "Nenhuma inscrição cancelada.",
};

async function carregarMinhas() {
  minhasCache = await api("/inscricoes/minhas");
  renderMinhas();
}

function filtrarMinhas(aba) {
  if (aba === "CANCELADAS") return minhasCache.filter((i) => i.status === "CANCELADA");
  // "Já participei" = sessão encerrada com presença registrada (é o que dá certificado).
  if (aba === "ENCERRADA") return minhasCache.filter((i) => i.momento === "ENCERRADA" && i.presente);
  if (aba === "SEM_PRESENCA") {
    return minhasCache.filter((i) => i.momento === "ENCERRADA" && i.status !== "CANCELADA" && !i.presente);
  }
  return minhasCache.filter((i) => i.momento === aba && i.status !== "CANCELADA");
}

function renderMinhas() {
  document.querySelectorAll("#minhas-abas .sub-aba").forEach((b) => {
    const qtd = filtrarMinhas(b.dataset.momento).length;
    b.classList.toggle("active", b.dataset.momento === minhasAbaAtual);
    b.dataset.qtd = qtd;
    b.textContent = `${b.textContent.replace(/ \(\d+\)$/, "")} (${qtd})`;
  });

  const itens = filtrarMinhas(minhasAbaAtual);
  if (itens.length === 0) {
    minhasLista.innerHTML = vazio(TEXTO_VAZIO_MINHAS[minhasAbaAtual]);
    return;
  }
  minhasLista.innerHTML = `
    <table class="data-table">
      <thead><tr><th>Sessão</th><th>Quando</th><th>Onde</th><th>Situação</th><th>Presença</th><th></th></tr></thead>
      <tbody>
        ${itens
          .map((i) => {
            const aviso = i.eventoCancelado
              ? `<div class="texto-ajuda">Evento cancelado${i.motivoCancelamentoEvento ? ": " + escapeHtml(i.motivoCancelamentoEvento) : ""}</div>`
              : "";
            return `
            <tr>
              <td><strong>${escapeHtml(i.sessaoTitulo)}</strong><div class="texto-ajuda">${escapeHtml(i.eventoTitulo)}</div>${aviso}</td>
              <td>${quandoSessao(i)}</td>
              <td>${escapeHtml(i.espacoNome || "—")}</td>
              <td>${badgeInscricao(i.status, i.extra, i.posicaoFila)}</td>
              <td>${i.status === "CONFIRMADA" ? badgePresenca(i.presente, i.presenteEm) : "—"}</td>
              <td class="actions">${botoesMinhaInscricao(i)}</td>
            </tr>`;
          })
          .join("")}
      </tbody>
    </table>`;
}

function botoesMinhaInscricao(i) {
  const botoes = [];
  // QR Code: inscrição confirmada, sem presença ainda, e a sessão ainda não acabou.
  if (i.status === "CONFIRMADA" && !i.presente && i.momento !== "ENCERRADA" && !i.eventoCancelado) {
    botoes.push(`<button class="btn btn-primary btn-sm" data-qr="${i.inscricaoId}">QR Code</button>`);
  }
  // Materiais (slides): para quem está confirmado, antes, durante e depois da sessão.
  if (i.status === "CONFIRMADA") {
    botoes.push(`<button class="btn btn-ghost btn-sm" data-materiais="${i.sessaoId}" data-titulo="${escapeHtml(i.sessaoTitulo)}">Materiais</button>`);
  }
  if (i.podeCancelar) {
    botoes.push(`<button class="btn btn-ghost btn-sm" data-cancelar="${i.inscricaoId}">Cancelar</button>`);
  }
  return botoes.join(" ");
}

document.getElementById("minhas-abas").addEventListener("click", (e) => {
  const aba = e.target.closest(".sub-aba");
  if (!aba) return;
  minhasAbaAtual = aba.dataset.momento;
  renderMinhas();
});

minhasLista.addEventListener("click", async (e) => {
  const qr = e.target.closest("[data-qr]");
  if (qr) {
    mostrarQrCode(qr.dataset.qr).catch((erro) => toast(erro.message, "error"));
    return;
  }
  const materiais = e.target.closest("[data-materiais]");
  if (materiais) {
    abrirMateriais(materiais.dataset.materiais, materiais.dataset.titulo, false).catch((erro) => toast(erro.message, "error"));
    return;
  }
  const cancelar = e.target.closest("[data-cancelar]");
  if (!cancelar) return;
  if (!confirm("Cancelar esta inscrição? Sua vaga será liberada para a próxima pessoa da fila.")) return;
  try {
    await api(`/inscricoes/${cancelar.dataset.cancelar}`, { method: "DELETE" });
    toast("Inscrição cancelada.");
    await carregarMinhas();
  } catch (erro) {
    toast(erro.message, "error");
  }
});

aoAbrirAba.minhas = carregarMinhas;

// ======================================================================
// DASHBOARD (organizador)
// ======================================================================

const dashboardConteudo = document.getElementById("dashboard-conteudo");
const cardInscritos = document.getElementById("card-inscritos");
const listaInscritos = document.getElementById("lista-inscritos");
const filtroStatusInscritos = document.getElementById("inscritos-filtro-status");
let inscritosAlvo = null; // { tipo: "sessoes" | "eventos", id, titulo }

const ROTULO_MOMENTO = { FUTURA: "Agendada", EM_ANDAMENTO: "Em andamento", ENCERRADA: "Encerrada" };

async function carregarDashboard() {
  const eventos = await api("/gestao/dashboard");
  if (eventos.length === 0) {
    dashboardConteudo.innerHTML = vazio("Nenhum evento cadastrado ainda.");
    return;
  }
  dashboardConteudo.innerHTML = eventos.map(blocoEventoDashboard).join("");
}

function blocoEventoDashboard(ev) {
  const statusBadge = { ABERTO: "success", ENCERRADO: "neutral", CANCELADO: "danger" };
  const linhas = ev.sessoes.length
    ? ev.sessoes
        .map(
          (s) => `
        <tr>
          <td>${escapeHtml(s.titulo)}<div class="texto-ajuda">${escapeHtml(s.espacoNome || "—")}</div></td>
          <td>${quandoSessao(s)}<div class="texto-ajuda">${ROTULO_MOMENTO[s.momento]}</div></td>
          <td class="num">${s.confirmadas} / ${s.vagas}</td>
          <td class="num">${s.extras}</td>
          <td class="num">${s.emEspera}</td>
          <td class="num">${s.canceladas}</td>
          <td class="num">${s.presentes}</td>
          <td class="actions"><button class="btn btn-ghost btn-sm" data-chamada="${s.sessaoId}" data-titulo="${escapeHtml(s.titulo)}">Chamada</button>
            <button class="btn btn-ghost btn-sm" data-inscritos-sessao="${s.sessaoId}" data-titulo="${escapeHtml(s.titulo)}">Inscritos</button></td>
        </tr>`
        )
        .join("")
    : `<tr class="empty-row"><td colspan="8">Sem sessões cadastradas.</td></tr>`;

  return `
    <div class="dashboard-evento">
      <div class="dashboard-evento-topo">
        <div>
          <strong>${escapeHtml(ev.titulo)}</strong> ${badge(ev.statusExibicao, statusBadge[ev.statusExibicao] || "neutral")}
          <div class="texto-ajuda">${dataBr(ev.dataInicio)} a ${dataBr(ev.dataFim)} · ${ev.totalSessoes} sessão(ões)</div>
        </div>
        <button class="btn btn-ghost btn-sm" data-inscritos-evento="${ev.eventoId}" data-titulo="${escapeHtml(ev.titulo)}">Todos os inscritos</button>
      </div>
      <div class="indicadores">
        <div class="indicador"><span>${ev.confirmadas}/${ev.vagas}</span>Confirmadas</div>
        <div class="indicador"><span>${ev.ocupacaoPercentual}%</span>Ocupação</div>
        <div class="indicador"><span>${ev.extras}</span>Extras</div>
        <div class="indicador"><span>${ev.emEspera}</span>Fila de espera</div>
        <div class="indicador"><span>${ev.canceladas}</span>Canceladas</div>
        <div class="indicador"><span>${ev.presentes}</span>Presenças</div>
      </div>
      <table class="data-table">
        <thead><tr><th>Sessão</th><th>Quando</th><th class="num">Confirmadas</th><th class="num">Extras</th><th class="num">Fila</th><th class="num">Canceladas</th><th class="num">Presentes</th><th></th></tr></thead>
        <tbody>${linhas}</tbody>
      </table>
    </div>`;
}

async function carregarInscritos() {
  if (!inscritosAlvo) return;
  const status = filtroStatusInscritos.value;
  const query = status ? `?status=${status}` : "";
  const inscritos = await api(`/gestao/${inscritosAlvo.tipo}/${inscritosAlvo.id}/inscricoes${query}`);
  document.getElementById("inscritos-titulo").textContent = `Inscritos — ${inscritosAlvo.titulo}`;
  cardInscritos.hidden = false;
  if (inscritos.length === 0) {
    listaInscritos.innerHTML = `<tr class="empty-row"><td colspan="6">Nenhuma inscrição registrada.</td></tr>`;
    return;
  }
  const mostrarSessao = inscritosAlvo.tipo === "eventos";
  listaInscritos.innerHTML = inscritos
    .map(
      (i) => `
      <tr>
        <td>${escapeHtml(i.nome)}${i.temConta ? "" : ' <span class="texto-ajuda">(sem conta)</span>'}
          ${mostrarSessao ? `<div class="texto-ajuda">${escapeHtml(i.sessaoTitulo)}</div>` : ""}</td>
        <td>${escapeHtml(i.email)}</td>
        <td>${badgeInscricao(i.status, i.extra, i.posicaoFila)}${
          i.registradaPor ? `<div class="texto-ajuda">registrado por ${escapeHtml(i.registradaPor)}</div>` : ""
        }</td>
        <td>${i.status === "CONFIRMADA" ? badgePresenca(i.presente, i.presenteEm) : "—"}${
          i.presencaRegistradaPor ? `<div class="texto-ajuda">por ${escapeHtml(i.presencaRegistradaPor)}</div>` : ""
        }</td>
        <td>${dataHoraBr(i.status === "CANCELADA" ? i.canceladaEm : i.criadaEm)}</td>
        <td class="actions">${botoesInscritoGestao(i)}</td>
      </tr>`
    )
    .join("");
}

function botoesInscritoGestao(i) {
  const botoes = [];
  if (i.status === "CONFIRMADA" && i.temConta && !i.presente) {
    botoes.push(`<button class="btn btn-ghost btn-sm" data-marcar-presenca="${i.inscricaoId}">Marcar presença</button>`);
  }
  if (i.presente) {
    botoes.push(`<button class="btn btn-ghost btn-sm" data-remover-presenca="${i.inscricaoId}">Remover presença</button>`);
  } else if (i.status !== "CANCELADA") {
    botoes.push(`<button class="btn btn-ghost btn-sm" data-cancelar-inscricao="${i.inscricaoId}">Cancelar</button>`);
  }
  return botoes.join(" ");
}

dashboardConteudo.addEventListener("click", (e) => {
  const chamada = e.target.closest("[data-chamada]");
  if (chamada) {
    abrirChamada(chamada.dataset.chamada, chamada.dataset.titulo).catch((erro) => toast(erro.message, "error"));
    return;
  }
  const sessao = e.target.closest("[data-inscritos-sessao]");
  const evento = e.target.closest("[data-inscritos-evento]");
  if (sessao) inscritosAlvo = { tipo: "sessoes", id: sessao.dataset.inscritosSessao, titulo: sessao.dataset.titulo };
  else if (evento) inscritosAlvo = { tipo: "eventos", id: evento.dataset.inscritosEvento, titulo: evento.dataset.titulo };
  else return;
  carregarInscritos()
    .then(() => cardInscritos.scrollIntoView({ behavior: "smooth" }))
    .catch((erro) => toast(erro.message, "error"));
});

listaInscritos.addEventListener("click", async (e) => {
  const marcar = e.target.closest("[data-marcar-presenca]");
  const remover = e.target.closest("[data-remover-presenca]");
  if (marcar || remover) {
    try {
      if (marcar) {
        marcar.disabled = true;
        const inscricao = await api(`/assistente/inscricoes/${marcar.dataset.marcarPresenca}/presenca`, { method: "POST" });
        toast(`Presença de ${inscricao.nome} registrada.`);
      } else {
        if (!confirm("Remover a presença desta pessoa? Use só se ela foi marcada por engano.")) return;
        const inscricao = await api(`/gestao/inscricoes/${remover.dataset.removerPresenca}/presenca`, { method: "DELETE" });
        toast(`Presença de ${inscricao.nome} removida.`);
      }
      await carregarInscritos();
      await carregarDashboard();
    } catch (erro) {
      toast(erro.message, "error");
      if (marcar) marcar.disabled = false;
    }
    return;
  }

  const botao = e.target.closest("[data-cancelar-inscricao]");
  if (!botao) return;
  if (!confirm("Cancelar esta inscrição? A pessoa será avisada por notificação e e-mail.")) return;
  try {
    await api(`/gestao/inscricoes/${botao.dataset.cancelarInscricao}`, { method: "DELETE" });
    toast("Inscrição cancelada.");
    await carregarInscritos();
    await carregarDashboard();
  } catch (erro) {
    toast(erro.message, "error");
  }
});

filtroStatusInscritos.addEventListener("change", () => carregarInscritos().catch((e) => toast(e.message, "error")));
document.getElementById("btn-atualizar-dashboard").addEventListener("click", () =>
  carregarDashboard().catch((e) => toast(e.message, "error"))
);

aoAbrirAba.dashboard = carregarDashboard;

// ======================================================================
// PORTA DO EVENTO (assistente) — pensada para o celular
// ======================================================================

const portaLista = document.getElementById("porta-lista");

async function carregarPorta() {
  const sessoes = await api("/assistente/sessoes");
  if (sessoes.length === 0) {
    portaLista.innerHTML = vazio("Nenhuma sessão acontecendo hoje.");
    return;
  }
  portaLista.innerHTML = sessoes.map(cartaoPorta).join("");
}

function cartaoPorta(s) {
  const tipo = s.podeRegistrarExtra ? "success" : s.momento === "EM_ANDAMENTO" ? "danger" : "neutral";
  const formulario = s.podeRegistrarExtra
    ? `<form class="form-extra form-card" data-sessao="${s.sessaoId}">
        <label>E-mail da conta da pessoa
          <input type="email" name="email" required placeholder="aluno@email.com" />
        </label>
        <button type="submit" class="btn btn-ghost btn-block">Registrar extra (já entra presente)</button>
      </form>`
    : "";
  return `
    <article class="card cartao-porta">
      <div class="cartao-topo">
        <span class="cartao-evento">${escapeHtml(s.eventoTitulo)}</span>
        <span>${hora(s.horaInicio)}–${hora(s.horaFim)}</span>
      </div>
      <h3>${escapeHtml(s.titulo)}</h3>
      <div class="texto-ajuda">${escapeHtml(s.espacoNome || "—")} · ${s.confirmadas}/${s.vagas} confirmadas (${s.extras} extra) · <strong>${s.presentes} presente(s)</strong></div>
      <p>${badge(s.situacao, tipo)}</p>
      <button type="button" class="btn btn-ghost btn-block" data-chamada="${s.sessaoId}" data-titulo="${escapeHtml(s.titulo)}">Lista de chamada</button>
      ${formulario}
    </article>`;
}

portaLista.addEventListener("submit", async (e) => {
  const form = e.target.closest(".form-extra");
  if (!form) return;
  e.preventDefault();
  const botao = form.querySelector('button[type="submit"]');
  botao.disabled = true;
  const dados = formToObject(form);
  try {
    const extra = await api(`/assistente/sessoes/${form.dataset.sessao}/extras`, {
      method: "POST",
      body: JSON.stringify({ email: dados.email }),
    });
    toast(`${extra.nome} registrado(a) como extra, com presença.`);
    await carregarPorta();
  } catch (erro) {
    toast(erro.message, "error");
    botao.disabled = false;
  }
});

portaLista.addEventListener("click", (e) => {
  const chamada = e.target.closest("[data-chamada]");
  if (!chamada) return;
  abrirChamada(chamada.dataset.chamada, chamada.dataset.titulo).catch((erro) => toast(erro.message, "error"));
});

document.getElementById("btn-atualizar-porta").addEventListener("click", () =>
  carregarPorta().catch((e) => toast(e.message, "error"))
);

aoAbrirAba.porta = carregarPorta;

// ======================================================================
// USUÁRIOS (organizador)
// ======================================================================

const listaUsuarios = document.getElementById("lista-usuarios");

async function carregarUsuarios() {
  const usuarios = await api("/usuarios");
  listaUsuarios.innerHTML = usuarios
    .map((u) => {
      const login = [u.temSenha ? "Senha" : null, u.contaMicrosoft ? "Microsoft" : null].filter(Boolean).join(" + ");
      const proprio = usuarioAtual && usuarioAtual.id === u.id;
      const opcoes = Object.keys(ROTULO_PAPEL)
        .map((p) => `<option value="${p}" ${p === u.papel ? "selected" : ""}>${ROTULO_PAPEL[p]}</option>`)
        .join("");
      return `
        <tr>
          <td>${escapeHtml(u.nome)}</td>
          <td>${escapeHtml(u.email)}</td>
          <td>${login}</td>
          <td>${
            proprio
              ? badge(ROTULO_PAPEL[u.papel], "neutral")
              : `<select data-papel-usuario="${u.id}">${opcoes}</select>`
          }</td>
          <td class="actions">${
            proprio
              ? ""
              : `<button class="btn-icon danger" data-excluir-usuario="${u.id}" data-nome="${escapeHtml(u.nome)}" title="Excluir conta">${ICON_DELETE}</button>`
          }</td>
        </tr>`;
    })
    .join("");
}

listaUsuarios.addEventListener("change", async (e) => {
  const select = e.target.closest("[data-papel-usuario]");
  if (!select) return;
  try {
    const usuario = await api(`/usuarios/${select.dataset.papelUsuario}/papel`, {
      method: "PUT",
      body: JSON.stringify({ papel: select.value }),
    });
    toast(`${usuario.nome} agora é ${ROTULO_PAPEL[usuario.papel]}. Vale quando a pessoa recarregar o sistema.`);
  } catch (erro) {
    toast(erro.message, "error");
    await carregarUsuarios();
  }
});

listaUsuarios.addEventListener("click", async (e) => {
  const botao = e.target.closest("[data-excluir-usuario]");
  if (!botao) return;
  const nome = botao.dataset.nome;
  if (
    !confirm(
      `Excluir a conta de ${nome}? As inscrições e notificações dela também serão apagadas. Não dá para desfazer.\n\n` +
        "Contas com presença, certificado ou atuação como assistente/organizador não podem ser excluídas."
    )
  ) {
    return;
  }
  botao.disabled = true;
  try {
    await api(`/usuarios/${botao.dataset.excluirUsuario}`, { method: "DELETE" });
    toast(`Conta de ${nome} excluída.`);
    await carregarUsuarios();
  } catch (erro) {
    toast(erro.message, "error");
    botao.disabled = false;
  }
});

aoAbrirAba.usuarios = carregarUsuarios;

// ======================================================================
// NOTIFICAÇÕES
// ======================================================================

const notificacoesLista = document.getElementById("notificacoes-lista");
const sinoContador = document.getElementById("sino-contador");

async function atualizarSino() {
  try {
    const { quantidade } = await api("/notificacoes/nao-lidas");
    sinoContador.textContent = quantidade > 9 ? "9+" : String(quantidade);
    sinoContador.hidden = quantidade === 0;
  } catch (e) {
    // sem conexão momentânea: tenta de novo no próximo ciclo
  }
}

async function carregarNotificacoes() {
  const notificacoes = await api("/notificacoes");
  if (notificacoes.length === 0) {
    notificacoesLista.innerHTML = vazio("Nenhuma notificação por enquanto.");
  } else {
    notificacoesLista.innerHTML = notificacoes
      .map(
        (n) => `
        <div class="notificacao ${n.lida ? "" : "nao-lida"}" data-notificacao="${n.id}">
          <div class="notificacao-topo"><strong>${escapeHtml(n.titulo)}</strong><span class="texto-ajuda">${dataHoraBr(n.criadaEm)}</span></div>
          <p>${escapeHtml(n.mensagem).replace(/\n/g, "<br>")}</p>
        </div>`
      )
      .join("");
  }
  await atualizarSino();
}

notificacoesLista.addEventListener("click", async (e) => {
  const item = e.target.closest(".notificacao.nao-lida");
  if (!item) return;
  try {
    await api(`/notificacoes/${item.dataset.notificacao}/lida`, { method: "POST" });
    item.classList.remove("nao-lida");
    await atualizarSino();
  } catch (erro) {
    toast(erro.message, "error");
  }
});

document.getElementById("btn-marcar-todas").addEventListener("click", async () => {
  try {
    await api("/notificacoes/lidas", { method: "POST" });
    await carregarNotificacoes();
  } catch (erro) {
    toast(erro.message, "error");
  }
});

document.getElementById("btn-sino").addEventListener("click", () => abrirAba("notificacoes"));
document.getElementById("sino-icone").innerHTML =
  '<svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" ' +
  'stroke-linecap="round" stroke-linejoin="round"><path d="M18 8a6 6 0 0 0-12 0c0 7-3 9-3 9h18s-3-2-3-9"/>' +
  '<path d="M13.73 21a2 2 0 0 1-3.46 0"/></svg>';

aoAbrirAba.notificacoes = carregarNotificacoes;
