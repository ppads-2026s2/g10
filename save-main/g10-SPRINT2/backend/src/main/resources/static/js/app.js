// ==========================================================================
// Auditório Inteligente — Frontend Client (Spring Boot Same-Origin API)
// SPRINT 2 — Gestão Admin Mackenzie
// ==========================================================================

const API = "/api";

// ---------- SVGs Utilitários ----------
const ICONS = {
  edit: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/><path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>`,
  delete: `<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18"/><path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/><line x1="10" y1="11" x2="10" y2="17"/><line x1="14" y1="11" x2="14" y2="17"/></svg>`,
  calendar: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"/><line x1="16" y1="2" x2="16" y2="6"/><line x1="8" y1="2" x2="8" y2="6"/><line x1="3" y1="10" x2="21" y2="10"/></svg>`,
  users: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M16 21v-2a4 4 0 0 0-4-4H6a4 4 0 0 0-4 4v2"/><circle cx="9" cy="7" r="4"/><path d="M22 21v-2a4 4 0 0 0-3-3.87"/><path d="M16 3.13a4 4 0 0 1 0 7.75"/></svg>`,
  location: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 10c0 6-8 12-8 12s-8-6-8-12a8 8 0 0 1 16 0Z"/><circle cx="12" cy="10" r="3"/></svg>`,
  tools: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M14.7 6.3a1 1 0 0 0 0 1.4l1.6 1.6a1 1 0 0 0 1.4 0l3.77-3.77a6 6 0 0 1-7.94 7.94l-6.91 6.91a2.12 2.12 0 0 1-3-3l6.91-6.91a6 6 0 0 1 7.94-7.94l-3.76 3.76z"/></svg>`,
  info: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>`,
  time: `<svg width="13" height="13" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><circle cx="12" cy="12" r="10"/><polyline points="12 6 12 12 16 14"/></svg>`,
  speaker: `<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M12 2a3 3 0 0 0-3 3v7a3 3 0 0 0 6 0V5a3 3 0 0 0-3-3Z"/><path d="M19 10v2a7 7 0 0 1-14 0v-2"/><line x1="12" y1="19" x2="12" y2="22"/></svg>`
};

// Imagens de referência para auditórios comuns Mackenzie
const AUDITORIUM_PHOTOS = {
  "ruy barbosa": "https://images.unsplash.com/photo-1544928147-79a2dbc1f389?auto=format&fit=crop&w=700&q=80",
  "calvino": "https://images.unsplash.com/photo-1517245386807-bb43f82c33c4?auto=format&fit=crop&w=700&q=80",
  "anfiteatro": "https://images.unsplash.com/photo-1587825140708-dfaf72ae4b04?auto=format&fit=crop&w=700&q=80",
  "padrao": "https://images.unsplash.com/photo-1492684223066-81342ee5ff30?auto=format&fit=crop&w=700&q=80"
};

function getAuditoriumPhoto(nome) {
  const n = (nome || "").toLowerCase();
  if (n.includes("ruy") || n.includes("barbosa")) return AUDITORIUM_PHOTOS["ruy barbosa"];
  if (n.includes("calvino") || n.includes("joão")) return AUDITORIUM_PHOTOS["calvino"];
  if (n.includes("anfiteatro") || n.includes("mackenzista")) return AUDITORIUM_PHOTOS["anfiteatro"];
  return AUDITORIUM_PHOTOS["padrao"];
}

// ---------- Helper API Fetch ----------
async function api(path, options = {}) {
  const res = await fetch(API + path, {
    headers: { "Content-Type": "application/json" },
    ...options,
  });

  if (res.status === 204) return null;

  const text = await res.text();
  const body = text ? JSON.parse(text) : null;

  if (!res.ok) {
    const mensagem = body && body.mensagem ? body.mensagem : `Erro ${res.status}`;
    throw new Error(mensagem);
  }
  return body;
}

// ---------- Notificações / Toasts ----------
function toast(message, type = "success") {
  const area = document.getElementById("toast-area");
  const el = document.createElement("div");
  el.className = `toast toast-${type}`;
  el.textContent = message;
  area.appendChild(el);
  setTimeout(() => el.remove(), 4500);
}

// ---------- Form Helpers ----------
function formToObject(form) {
  const data = {};
  new FormData(form).forEach((value, key) => {
    data[key] = value;
  });
  form.querySelectorAll('input[type="checkbox"]').forEach((cb) => {
    data[cb.name] = cb.checked;
  });
  return data;
}

function fillForm(form, obj) {
  Object.entries(obj).forEach(([key, value]) => {
    const field = form.querySelector(`[name="${key}"]`);
    if (!field) return;
    if (field.type === "checkbox") field.checked = !!value;
    else field.value = value ?? "";
  });
}

function resetForm(form) {
  form.reset();
  const idField = form.querySelector('input[name="id"]');
  if (idField) idField.value = "";
}

function escapeHtml(str) {
  if (str === null || str === undefined) return "";
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

// ---------- Controle de Modais ----------
function openModal(modalId) {
  const modal = document.getElementById(modalId);
  if (modal) {
    modal.classList.add("open");
  }
}

function closeModal(modalId) {
  const modal = document.getElementById(modalId);
  if (modal) {
    modal.classList.remove("open");
  }
}

// Fechamento genérico de modais ao clicar no X, botão fechar ou backdrop
document.addEventListener("click", (e) => {
  if (e.target.matches("[data-close-modal]") || e.target.closest("[data-close-modal]")) {
    const modal = e.target.closest(".modal-backdrop");
    if (modal) modal.classList.remove("open");
  } else if (e.target.classList.contains("modal-backdrop")) {
    e.target.classList.remove("open");
  }
});

// ---------- Navegação por Abas (Sidebar) ----------
const navButtons = document.querySelectorAll(".sidebar-nav .nav-item");
const tabPanels = document.querySelectorAll(".tab-panel");

navButtons.forEach((btn) => {
  btn.addEventListener("click", () => {
    const targetTab = btn.dataset.tab;
    navButtons.forEach((b) => b.classList.remove("active"));
    tabPanels.forEach((p) => (p.style.display = "none"));

    btn.classList.add("active");
    const activePanel = document.getElementById(`panel-${targetTab}`);
    if (activePanel) {
      activePanel.style.display = "block";
    }

    // Fecha sidebar no mobile ao trocar de aba
    document.getElementById("sidebar").classList.remove("mobile-open");
  });
});

// Botão menu mobile
document.getElementById("btn-toggle-sidebar").addEventListener("click", () => {
  document.getElementById("sidebar").classList.toggle("mobile-open");
});

// Botão rápido "+ Novo Evento" na barra lateral
document.getElementById("sidebar-btn-novo-evento").addEventListener("click", () => {
  resetForm(document.getElementById("form-evento"));
  document.getElementById("modal-evento-title").textContent = "Novo Evento";
  openModal("modal-evento");
});

// ==========================================================================
// 1. GESTÃO DE ESPAÇOS / AUDITÓRIOS (Protótipo Figma: Gestão de Auditórios)
// ==========================================================================

const gridEspacos = document.getElementById("grid-espacos-cards");
const formEspaco = document.getElementById("form-espaco");
const btnAbrirModalEspaco = document.getElementById("btn-abrir-modal-espaco");
let cacheEspacos = [];

btnAbrirModalEspaco.addEventListener("click", () => {
  resetForm(formEspaco);
  document.getElementById("modal-espaco-title").textContent = "Novo Local / Auditório";
  updateModalEspacoVisibility();
  openModal("modal-espaco");
});

// Alterna visibilidade dos campos específicos para Físico vs Online
function updateModalEspacoVisibility() {
  const tipo = formEspaco.querySelector('[name="tipo"]').value;
  const groupFisico = document.getElementById("group-espaco-fisico");
  const groupOnline = document.getElementById("group-espaco-online");

  if (tipo === "ONLINE") {
    groupFisico.style.display = "none";
    groupOnline.style.display = "grid";
  } else if (tipo === "FISICO") {
    groupFisico.style.display = "grid";
    groupOnline.style.display = "none";
  } else {
    // Híbrido
    groupFisico.style.display = "grid";
    groupOnline.style.display = "grid";
  }
}

formEspaco.querySelector('[name="tipo"]').addEventListener("change", updateModalEspacoVisibility);

async function loadEspacos() {
  try {
    cacheEspacos = await api("/espacos");
    renderEspacos(cacheEspacos);
    await populateEspacoSelects(cacheEspacos);
  } catch (e) {
    toast("Erro ao carregar auditórios: " + e.message, "error");
  }
}

function renderEspacos(espacos) {
  gridEspacos.innerHTML = "";

  if (espacos.length === 0) {
    gridEspacos.innerHTML = `
      <div style="grid-column: 1 / -1; text-align: center; padding: 48px; background:#fff; border-radius: var(--radius-md); border:1px solid var(--border);">
        <p style="color: var(--text-muted); font-size: 15px;">Nenhum auditório ou local cadastrado ainda.</p>
        <button type="button" class="btn btn-primary" style="margin-top: 14px;" onclick="document.getElementById('btn-abrir-modal-espaco').click()">
          Cadastrar Primeiro Auditório
        </button>
      </div>`;
    return;
  }

  espacos.forEach((e) => {
    const card = document.createElement("div");
    card.className = "auditorio-card";

    // Status: ATIVO, OCUPADO (em tempo real) ou INATIVO
    const status = e.statusExibicao || "ATIVO";
    let statusClass = "ativo";
    let statusText = "Ativo";
    if (status === "OCUPADO") {
      statusClass = "ocupado";
      statusText = "Ocupado";
    } else if (status === "INATIVO") {
      statusClass = "inativo";
      statusText = "Inativo / Manutenção";
    }

    // Imagem do auditório
    const foto = getAuditoriumPhoto(e.nome);

    // Localização formatada
    const localizacao = e.predioNome
      ? `${e.predioNome}, ${e.campusNome || "Campus Higienópolis"}`
      : e.plataformaOnline
      ? `Online (${e.plataformaOnline})`
      : "Espaço Remoto";

    // Recursos
    const recursosStr =
      e.recursos && e.recursos.length > 0
        ? e.recursos.join(", ")
        : e.tipo === "ONLINE"
        ? "Transmissão digital"
        : "Projetor, Sistema de Som, Wi-Fi";

    // Descrição ou observação
    const desc = e.observacao || `${localizacao}. Espaço acadêmico dedicado a conferências, palestras e atividades institucionais.`;

    card.innerHTML = `
      <div class="auditorio-thumb" style="background-image: url('${foto}');">
        <div class="auditorio-status-pill">
          <span class="status-dot ${statusClass}"></span>
          ${statusText}
        </div>
      </div>
      <div class="auditorio-card-body">
        <h3 class="auditorio-title">${escapeHtml(e.nome)}</h3>
        <p class="auditorio-desc">${escapeHtml(desc)}</p>

        <div class="auditorio-meta-list">
          <div class="meta-row">
            ${ICONS.users}
            <span>Capacidade: <strong>${e.capacidade ? e.capacidade + " lugares" : "Ilimitada (Online)"}</strong></span>
          </div>
          <div class="meta-row">
            ${ICONS.location}
            <span>${escapeHtml(localizacao)}</span>
          </div>
          <div class="meta-row">
            ${ICONS.tools}
            <span>${escapeHtml(recursosStr)}</span>
          </div>
        </div>
      </div>
      <div class="auditorio-card-footer">
        <button type="button" class="auditorio-action-btn edit-btn" data-edit-espaco="${e.id}">
          ${ICONS.edit} Editar
        </button>
        <button type="button" class="auditorio-action-btn delete-btn" data-delete-espaco="${e.id}" title="Excluir espaço">
          ${ICONS.delete} Excluir
        </button>
      </div>
    `;

    gridEspacos.appendChild(card);
  });

  // Ações de editar e excluir
  gridEspacos.querySelectorAll("[data-edit-espaco]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const espacoId = btn.dataset.editEspaco;
      const espaco = cacheEspacos.find((x) => x.id == espacoId);
      if (!espaco) return;

      fillForm(formEspaco, {
        ...espaco,
        recursos: (espaco.recursos || []).join(", "),
      });
      document.getElementById("modal-espaco-title").textContent = "Editar Auditório";
      updateModalEspacoVisibility();
      openModal("modal-espaco");
    });
  });

  gridEspacos.querySelectorAll("[data-delete-espaco]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const espacoId = btn.dataset.deleteEspaco;
      if (!confirm("Tem certeza que deseja excluir este auditório? Só será possível se não houver sessões agendadas.")) return;
      try {
        await api(`/espacos/${espacoId}`, { method: "DELETE" });
        toast("Auditório excluído com sucesso.");
        await loadEspacos();
      } catch (e) {
        toast(e.message, "error");
      }
    });
  });
}

// Submissão do formulário de Espaço / Auditório
formEspaco.addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = formToObject(formEspaco);
  const id = data.id;
  delete data.id;

  data.recursos = data.recursos
    ? data.recursos
        .split(",")
        .map((s) => s.trim())
        .filter((s) => s.length > 0)
    : [];

  if (data.capacidade === "") delete data.capacidade;
  if (!data.predioId) delete data.predioId;

  try {
    if (id) {
      await api(`/espacos/${id}`, { method: "PUT", body: JSON.stringify(data) });
      toast("Auditório atualizado com sucesso.");
    } else {
      await api("/espacos", { method: "POST", body: JSON.stringify(data) });
      toast("Auditório criado com sucesso.");
    }
    closeModal("modal-espaco");
    resetForm(formEspaco);
    await loadEspacos();
  } catch (err) {
    toast(err.message, "error");
  }
});

// ==========================================================================
// 2. GESTÃO DE EVENTOS (Protótipo: 970 / 747 + Spec da Sprint 2)
// ==========================================================================

const listEventosTable = document.getElementById("list-eventos-table");
const formEvento = document.getElementById("form-evento");
const btnAbrirModalEvento = document.getElementById("btn-abrir-modal-evento");
const filtroEventoBusca = document.getElementById("filtro-evento-busca");
const filtroEventoStatus = document.getElementById("filtro-evento-status");
const modalCancelarEvento = document.getElementById("modal-cancelar-evento");
const formCancelarEvento = document.getElementById("form-cancelar-evento");

let cacheEventos = [];

btnAbrirModalEvento.addEventListener("click", () => {
  resetForm(formEvento);
  document.getElementById("modal-evento-title").textContent = "Novo Evento";
  openModal("modal-evento");
});

async function loadEventos() {
  try {
    cacheEventos = await api("/eventos");
    atualizarMetricasEventos(cacheEventos);
    filtrarERenderizarEventos();
    await populateEventoSelects(cacheEventos);
  } catch (e) {
    toast("Erro ao carregar eventos: " + e.message, "error");
  }
}

function atualizarMetricasEventos(eventos) {
  const total = eventos.length;
  const abertos = eventos.filter((e) => e.statusExibicao === "ABERTO").length;
  const encerrados = eventos.filter((e) => e.statusExibicao === "ENCERRADO").length;
  const cancelados = eventos.filter((e) => e.statusExibicao === "CANCELADO").length;

  document.getElementById("stat-total-eventos").textContent = total;
  document.getElementById("stat-eventos-abertos").textContent = abertos;
  document.getElementById("stat-eventos-encerrados").textContent = encerrados;
  document.getElementById("stat-eventos-cancelados").textContent = cancelados;
}

function filtrarERenderizarEventos() {
  const termo = (filtroEventoBusca.value || "").toLowerCase();
  const statusFiltro = filtroEventoStatus.value;

  const filtrados = cacheEventos.filter((ev) => {
    const matchTermo =
      ev.titulo.toLowerCase().includes(termo) ||
      (ev.descricao && ev.descricao.toLowerCase().includes(termo));
    const matchStatus = !statusFiltro || ev.statusExibicao === statusFiltro;
    return matchTermo && matchStatus;
  });

  renderEventos(filtrados);
}

filtroEventoBusca.addEventListener("input", filtrarERenderizarEventos);
filtroEventoStatus.addEventListener("change", filtrarERenderizarEventos);

// Campo de busca da topbar filtra tanto auditórios quanto eventos
document.getElementById("global-search-input").addEventListener("input", (e) => {
  const val = e.target.value.toLowerCase();
  // Filtra auditórios se estiver na aba de auditórios
  const espacosFiltrados = cacheEspacos.filter((esp) =>
    esp.nome.toLowerCase().includes(val) ||
    (esp.predioNome && esp.predioNome.toLowerCase().includes(val))
  );
  renderEspacos(espacosFiltrados);

  // Sincroniza busca de eventos
  filtroEventoBusca.value = e.target.value;
  filtrarERenderizarEventos();
});

function renderEventos(eventos) {
  listEventosTable.innerHTML = "";

  if (eventos.length === 0) {
    listEventosTable.innerHTML = `
      <tr>
        <td colspan="4" style="text-align:center; padding: 32px; color: var(--text-muted);">
          Nenhum evento encontrado.
        </td>
      </tr>`;
    return;
  }

  const badgeMap = {
    ABERTO: "badge-success",
    ENCERRADO: "badge-neutral",
    CANCELADO: "badge-danger",
  };

  eventos.forEach((ev) => {
    const tr = document.createElement("tr");

    const statusBadge = `<span class="badge ${badgeMap[ev.statusExibicao] || "badge-neutral"}">${ev.statusExibicao}</span>`;
    const tooltipCancelamento = ev.motivoCancelamento
      ? `<span title="Motivo: ${escapeHtml(ev.motivoCancelamento)}" style="cursor:help; margin-left:6px; color:var(--danger);">${ICONS.info}</span>`
      : "";

    tr.innerHTML = `
      <td>
        <div class="row-title">${escapeHtml(ev.titulo)}</div>
        <div class="row-sub">${escapeHtml(ev.descricao || "Sem descrição informada")}</div>
      </td>
      <td>
        <div style="font-weight:500;">${ev.dataInicio} &rarr; ${ev.dataFim}</div>
      </td>
      <td>
        ${statusBadge}${tooltipCancelamento}
      </td>
      <td class="actions">
        <button type="button" class="btn btn-secondary" style="padding: 5px 10px; font-size:12px;" data-ver-sessoes="${ev.id}" title="Ver Programação">
          ${ICONS.calendar} Sessões
        </button>
        <button type="button" class="icon-button" data-edit-evento="${ev.id}" title="Editar evento">
          ${ICONS.edit}
        </button>
        <button type="button" class="icon-button" style="color:var(--danger);" data-delete-evento="${ev.id}" title="Excluir ou Cancelar">
          ${ICONS.delete}
        </button>
      </td>
    `;

    listEventosTable.appendChild(tr);
  });

  // Botão para ver sessões do evento na aba de Programação
  listEventosTable.querySelectorAll("[data-ver-sessoes]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const id = btn.dataset.verSessoes;
      const tabSessoesBtn = document.querySelector('.sidebar-nav [data-tab="sessoes"]');
      if (tabSessoesBtn) tabSessoesBtn.click();
      const select = document.getElementById("sessao-evento-select");
      if (select) {
        select.value = id;
        select.dispatchEvent(new Event("change"));
      }
    });
  });

  // Editar Evento
  listEventosTable.querySelectorAll("[data-edit-evento]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const id = btn.dataset.editEvento;
      const ev = cacheEventos.find((x) => x.id == id);
      if (!ev) return;
      fillForm(formEvento, ev);
      document.getElementById("modal-evento-title").textContent = "Editar Evento";
      openModal("modal-evento");
    });
  });

  // Excluir ou Cancelar Evento (Regra de negócio da Spec da Sprint 2)
  listEventosTable.querySelectorAll("[data-delete-evento]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const id = btn.dataset.deleteEvento;
      const ev = cacheEventos.find((x) => x.id == id);

      if (!confirm(`Deseja excluir ou cancelar o evento "${ev ? ev.titulo : id}"?`)) return;

      try {
        // Tenta exclusão direta (funciona se não tiver sessões)
        await api(`/eventos/${id}`, { method: "DELETE" });
        toast("Evento excluído com sucesso.");
        await loadEventos();
      } catch (err) {
        // Se a API exigir motivo (o evento já possui sessões cadastradas), abrimos o modal específico
        document.getElementById("cancelar-evento-id").value = id;
        document.getElementById("cancelar-evento-motivo").value = "";
        document.getElementById("cancelar-evento-aviso").textContent =
          `${err.message}. Como o evento já possui sessões, informe o motivo para registrar o cancelamento oficial:`;
        openModal("modal-cancelar-evento");
      }
    });
  });
}

// Submissão do modal de cancelamento com motivo
formCancelarEvento.addEventListener("submit", async (e) => {
  e.preventDefault();
  const id = document.getElementById("cancelar-evento-id").value;
  const motivo = document.getElementById("cancelar-evento-motivo").value.trim();

  if (!motivo) {
    toast("O motivo do cancelamento é obrigatório.", "error");
    return;
  }

  try {
    await api(`/eventos/${id}?motivo=${encodeURIComponent(motivo)}`, { method: "DELETE" });
    toast("Evento cancelado e motivo registrado com sucesso.");
    closeModal("modal-cancelar-evento");
    await loadEventos();
  } catch (err) {
    toast(err.message, "error");
  }
});

// Submissão do formulário de Evento (Criar / Editar)
formEvento.addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = formToObject(formEvento);
  const id = data.id;
  delete data.id;

  try {
    if (id) {
      await api(`/eventos/${id}`, { method: "PUT", body: JSON.stringify(data) });
      toast("Evento atualizado com sucesso.");
    } else {
      await api("/eventos", { method: "POST", body: JSON.stringify(data) });
      toast("Evento criado com sucesso.");
    }
    closeModal("modal-evento");
    resetForm(formEvento);
    await loadEventos();
  } catch (err) {
    toast(err.message, "error");
  }
});

// ==========================================================================
// 3. SESSÕES / PROGRAMAÇÃO (Protótipo: media_1790540932761.png + RN01)
// ==========================================================================

const sessaoEventoSelect = document.getElementById("sessao-evento-select");
const listSessoesTimeline = document.getElementById("list-sessoes-timeline");
const formSessao = document.getElementById("form-sessao");
const btnAbrirModalSessao = document.getElementById("btn-abrir-modal-sessao");

let cacheSessoes = [];

btnAbrirModalSessao.addEventListener("click", () => {
  const eventoId = sessaoEventoSelect.value;
  if (!eventoId) {
    toast("Selecione um evento antes de cadastrar uma sessão.", "error");
    return;
  }
  resetForm(formSessao);
  document.getElementById("modal-sessao-title").textContent = "Nova Sessão";

  // Preenche as datas com as datas do evento como sugestão
  const ev = cacheEventos.find((x) => x.id == eventoId);
  if (ev) {
    formSessao.querySelector('[name="dataInicio"]').value = ev.dataInicio;
    formSessao.querySelector('[name="dataFim"]').value = ev.dataInicio;
  }

  openModal("modal-sessao");
});

async function loadSessoes() {
  const eventoId = sessaoEventoSelect.value;
  const periodoSpan = document.getElementById("sessao-evento-periodo");

  if (!eventoId) {
    listSessoesTimeline.innerHTML = `
      <div style="text-align: center; padding: 40px; background:#fff; border-radius: var(--radius-md); border:1px solid var(--border);">
        <p style="color: var(--text-muted);">Selecione um evento acima para visualizar e gerenciar a programação.</p>
      </div>`;
    periodoSpan.textContent = "";
    return;
  }

  const ev = cacheEventos.find((x) => x.id == eventoId);
  if (ev) {
    periodoSpan.textContent = `Período do evento: ${ev.dataInicio} a ${ev.dataFim}`;
  }

  try {
    cacheSessoes = await api(`/sessoes?eventoId=${eventoId}`);
    renderSessoes(cacheSessoes);
  } catch (e) {
    toast("Erro ao carregar sessões: " + e.message, "error");
  }
}

sessaoEventoSelect.addEventListener("change", loadSessoes);

function renderSessoes(sessoes) {
  listSessoesTimeline.innerHTML = "";

  if (sessoes.length === 0) {
    listSessoesTimeline.innerHTML = `
      <div style="text-align: center; padding: 48px; background:#fff; border-radius: var(--radius-md); border:1px solid var(--border);">
        <p style="color: var(--text-muted); font-size: 15px;">Nenhuma sessão cadastrada para este evento ainda.</p>
        <button type="button" class="btn btn-primary" style="margin-top: 14px;" onclick="document.getElementById('btn-abrir-modal-sessao').click()">
          Adicionar Primeira Sessão
        </button>
      </div>`;
    return;
  }

  sessoes.forEach((s) => {
    const card = document.createElement("div");
    card.className = "session-card";

    const periodoFormatado = `${s.dataInicio} das ${s.horaInicio} às ${s.horaFim}`;
    const palestranteInfo = s.nomePalestrante ? `${ICONS.speaker} <span>${escapeHtml(s.nomePalestrante)}</span>` : "";

    card.innerHTML = `
      <div class="session-info">
        <div class="session-badge-time">
          ${ICONS.time} ${periodoFormatado}
        </div>
        <div class="session-title">${escapeHtml(s.titulo)}</div>
        <div class="session-details">
          <span>${ICONS.location} <strong>${escapeHtml(s.espacoNome || "Auditório não especificado")}</strong></span>
          <span>${ICONS.users} <strong>${s.vagas} vagas</strong></span>
          <span class="badge badge-neutral">${s.tipo}</span>
          ${palestranteInfo}
        </div>
        ${s.descricao ? `<div style="font-size:12.5px; color:var(--text-muted); margin-top:4px;">${escapeHtml(s.descricao)}</div>` : ""}
      </div>
      <div class="session-actions">
        <button type="button" class="icon-button" data-edit-sessao="${s.id}" title="Editar sessão">
          ${ICONS.edit}
        </button>
        <button type="button" class="icon-button" style="color:var(--danger);" data-delete-sessao="${s.id}" title="Excluir sessão">
          ${ICONS.delete}
        </button>
      </div>
    `;

    listSessoesTimeline.appendChild(card);
  });

  // Editar Sessão
  listSessoesTimeline.querySelectorAll("[data-edit-sessao]").forEach((btn) => {
    btn.addEventListener("click", () => {
      const id = btn.dataset.editSessao;
      const s = cacheSessoes.find((x) => x.id == id);
      if (!s) return;
      fillForm(formSessao, s);
      document.getElementById("modal-sessao-title").textContent = "Editar Sessão";
      openModal("modal-sessao");
    });
  });

  // Excluir Sessão
  listSessoesTimeline.querySelectorAll("[data-delete-sessao]").forEach((btn) => {
    btn.addEventListener("click", async () => {
      const id = btn.dataset.deleteSessao;
      if (!confirm("Tem certeza que deseja excluir esta sessão da programação?")) return;
      try {
        await api(`/sessoes/${id}`, { method: "DELETE" });
        toast("Sessão excluída com sucesso.");
        await loadSessoes();
      } catch (err) {
        toast(err.message, "error");
      }
    });
  });
}

// Submissão de Sessão (com proteção contra Conflito de Horário/Espaço RN01)
formSessao.addEventListener("submit", async (e) => {
  e.preventDefault();
  const eventoId = sessaoEventoSelect.value;
  if (!eventoId) {
    toast("Selecione um evento primeiro.", "error");
    return;
  }

  const data = formToObject(formSessao);
  const id = data.id;
  delete data.id;
  data.eventoId = Number(eventoId);
  data.espacoId = Number(data.espacoId);
  data.vagas = Number(data.vagas);

  try {
    if (id) {
      await api(`/sessoes/${id}`, { method: "PUT", body: JSON.stringify(data) });
      toast("Sessão atualizada com sucesso.");
    } else {
      await api("/sessoes", { method: "POST", body: JSON.stringify(data) });
      toast("Sessão criada e adicionada à programação.");
    }
    closeModal("modal-sessao");
    resetForm(formSessao);
    await loadSessoes();
  } catch (err) {
    // Alerta visual de conflito de horário/sala ou validação
    toast(err.message, "error");
  }
});

// ==========================================================================
// 4. CAMPUS E PRÉDIOS (Hierarquia de Infraestrutura)
// ==========================================================================

const listCampusTable = document.getElementById("list-campus-table");
const listPrediosTable = document.getElementById("list-predios-table");
const formCampus = document.getElementById("form-campus");
const formPredio = document.getElementById("form-predio");
const boxFormCampus = document.getElementById("box-form-campus");
const boxFormPredio = document.getElementById("box-form-predio");

document.getElementById("btn-novo-campus").addEventListener("click", () => {
  resetForm(formCampus);
  boxFormCampus.style.display = "block";
});
document.getElementById("btn-cancelar-campus").addEventListener("click", () => {
  boxFormCampus.style.display = "none";
});

document.getElementById("btn-novo-predio").addEventListener("click", () => {
  resetForm(formPredio);
  boxFormPredio.style.display = "block";
});
document.getElementById("btn-cancelar-predio").addEventListener("click", () => {
  boxFormPredio.style.display = "none";
});

async function loadCampi() {
  try {
    const campi = await api("/campi");
    renderCampi(campi);
    await populateCampusSelects(campi);
  } catch (e) {
    toast("Erro ao carregar campi: " + e.message, "error");
  }
}

function renderCampi(campi) {
  listCampusTable.innerHTML = "";
  if (campi.length === 0) {
    listCampusTable.innerHTML = `<tr><td colspan="4" style="text-align:center; color:var(--text-muted); padding:20px;">Nenhum campus cadastrado.</td></tr>`;
    return;
  }
  campi.forEach((c) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><strong>${escapeHtml(c.nome)}</strong></td>
      <td>${escapeHtml(c.cidade || "—")}</td>
      <td><span class="badge ${c.ativo ? "badge-success" : "badge-neutral"}">${c.ativo ? "Ativo" : "Inativo"}</span></td>
      <td class="actions">
        <button type="button" class="icon-button" data-edit-campus="${c.id}">${ICONS.edit}</button>
        <button type="button" class="icon-button" style="color:var(--danger);" data-delete-campus="${c.id}">${ICONS.delete}</button>
      </td>
    `;
    listCampusTable.appendChild(tr);
  });

  listCampusTable.querySelectorAll("[data-edit-campus]").forEach((b) => {
    b.addEventListener("click", () => {
      const c = campi.find((x) => x.id == b.dataset.editCampus);
      if (!c) return;
      fillForm(formCampus, c);
      boxFormCampus.style.display = "block";
    });
  });

  listCampusTable.querySelectorAll("[data-delete-campus]").forEach((b) => {
    b.addEventListener("click", async () => {
      if (!confirm("Excluir este campus? Só é possível se não houver prédios vinculados.")) return;
      try {
        await api(`/campi/${b.dataset.deleteCampus}`, { method: "DELETE" });
        toast("Campus excluído.");
        await loadCampi();
      } catch (err) {
        toast(err.message, "error");
      }
    });
  });
}

formCampus.addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = formToObject(formCampus);
  const id = data.id;
  delete data.id;
  try {
    if (id) await api(`/campi/${id}`, { method: "PUT", body: JSON.stringify(data) });
    else await api("/campi", { method: "POST", body: JSON.stringify(data) });
    toast(id ? "Campus atualizado." : "Campus criado.");
    boxFormCampus.style.display = "none";
    await loadCampi();
  } catch (err) {
    toast(err.message, "error");
  }
});

async function loadPredios() {
  try {
    const predios = await api("/predios");
    renderPredios(predios);
    await populatePredioSelects(predios);
  } catch (e) {
    toast("Erro ao carregar prédios: " + e.message, "error");
  }
}

function renderPredios(predios) {
  listPrediosTable.innerHTML = "";
  if (predios.length === 0) {
    listPrediosTable.innerHTML = `<tr><td colspan="4" style="text-align:center; color:var(--text-muted); padding:20px;">Nenhum prédio cadastrado.</td></tr>`;
    return;
  }
  predios.forEach((p) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td><strong>${escapeHtml(p.nome)}</strong></td>
      <td>${escapeHtml(p.campusNome || "—")}</td>
      <td><span class="badge ${p.ativo ? "badge-success" : "badge-neutral"}">${p.ativo ? "Ativo" : "Inativo"}</span></td>
      <td class="actions">
        <button type="button" class="icon-button" data-edit-predio="${p.id}">${ICONS.edit}</button>
        <button type="button" class="icon-button" style="color:var(--danger);" data-delete-predio="${p.id}">${ICONS.delete}</button>
      </td>
    `;
    listPrediosTable.appendChild(tr);
  });

  listPrediosTable.querySelectorAll("[data-edit-predio]").forEach((b) => {
    b.addEventListener("click", () => {
      const p = predios.find((x) => x.id == b.dataset.editPredio);
      if (!p) return;
      fillForm(formPredio, p);
      boxFormPredio.style.display = "block";
    });
  });

  listPrediosTable.querySelectorAll("[data-delete-predio]").forEach((b) => {
    b.addEventListener("click", async () => {
      if (!confirm("Excluir este prédio? Só é possível se não houver auditórios vinculados.")) return;
      try {
        await api(`/predios/${b.dataset.deletePredio}`, { method: "DELETE" });
        toast("Prédio excluído.");
        await loadPredios();
      } catch (err) {
        toast(err.message, "error");
      }
    });
  });
}

formPredio.addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = formToObject(formPredio);
  const id = data.id;
  delete data.id;
  try {
    if (id) await api(`/predios/${id}`, { method: "PUT", body: JSON.stringify(data) });
    else await api("/predios", { method: "POST", body: JSON.stringify(data) });
    toast(id ? "Prédio atualizado." : "Prédio criado.");
    boxFormPredio.style.display = "none";
    await loadPredios();
    await loadEspacos();
  } catch (err) {
    toast(err.message, "error");
  }
});

// ---------- População dos Selects ----------
async function populateCampusSelects(campi) {
  const select = document.querySelector('#form-predio select[name="campusId"]');
  if (!select) return;
  const curr = select.value;
  select.innerHTML = campi.map((c) => `<option value="${c.id}">${escapeHtml(c.nome)}</option>`).join("");
  if (curr) select.value = curr;
}

async function populatePredioSelects(predios) {
  const select = document.getElementById("modal-select-predio");
  if (!select) return;
  const curr = select.value;
  select.innerHTML =
    `<option value="">Selecione o Prédio...</option>` +
    predios.map((p) => `<option value="${p.id}">${escapeHtml(p.nome)} (${escapeHtml(p.campusNome)})</option>`).join("");
  if (curr) select.value = curr;
}

async function populateEspacoSelects(espacos) {
  const select = document.getElementById("modal-select-espaco-sessao");
  if (!select) return;
  const curr = select.value;
  select.innerHTML =
    `<option value="">Selecione o Auditório / Espaço...</option>` +
    espacos.map((e) => `<option value="${e.id}">${escapeHtml(e.nome)} (${e.tipo}${e.capacidade ? " - " + e.capacidade + " lug." : ""})</option>`).join("");
  if (curr) select.value = curr;
}

async function populateEventoSelects(eventos) {
  const select = document.getElementById("sessao-evento-select");
  if (!select) return;
  const curr = select.value;
  select.innerHTML =
    `<option value="">Selecione um evento...</option>` +
    eventos.map((ev) => `<option value="${ev.id}">${escapeHtml(ev.titulo)} (${ev.statusExibicao})</option>`).join("");
  if (curr) select.value = curr;
}

// ==========================================================================
// INICIALIZAÇÃO DA APLICAÇÃO
// ==========================================================================

async function init() {
  try {
    await loadCampi();
    await loadPredios();
    await loadEspacos();
    await loadEventos();

    // Se houver eventos, seleciona o primeiro para carregar sessões
    if (cacheEventos.length > 0) {
      sessaoEventoSelect.value = cacheEventos[0].id;
      await loadSessoes();
    }
  } catch (err) {
    toast("Erro ao conectar à API do backend: " + err.message, "error");
  }
}

init();
