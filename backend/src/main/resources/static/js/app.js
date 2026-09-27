// Front-end simples do Auditório Inteligente.
// Serve como fallback funcional enquanto o protótipo definitivo (Figma) não fica pronto.
// Roda na mesma origem da API (servido pelo próprio Spring Boot), então não precisa
// de configuração de URL nem se preocupar com CORS.

const API = "/api";

// ---------- Ícones (SVG inline, sem depender de nenhuma lib externa) ----------

const ICON_EDIT =
  '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" ' +
  'stroke-linecap="round" stroke-linejoin="round"><path d="M12 20h9"/>' +
  '<path d="M16.5 3.5a2.121 2.121 0 0 1 3 3L7 19l-4 1 1-4Z"/></svg>';

const ICON_DELETE =
  '<svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" ' +
  'stroke-linecap="round" stroke-linejoin="round"><path d="M3 6h18"/>' +
  '<path d="M19 6v14a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2V6m3 0V4a2 2 0 0 1 2-2h4a2 2 0 0 1 2 2v2"/>' +
  '<line x1="10" y1="11" x2="10" y2="17"/><line x1="14" y1="11" x2="14" y2="17"/></svg>';

const ICON_INFO =
  '<svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" ' +
  'stroke-linecap="round" stroke-linejoin="round"><circle cx="12" cy="12" r="10"/>' +
  '<line x1="12" y1="16" x2="12" y2="12"/><line x1="12" y1="8" x2="12.01" y2="8"/></svg>';

// ---------- Helpers genéricos ----------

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

function toast(message, type = "success") {
  const area = document.getElementById("toast-area");
  const el = document.createElement("div");
  el.className = `toast toast-${type}`;
  el.textContent = message;
  area.appendChild(el);
  setTimeout(() => el.remove(), 4500);
}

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

function resetForm(form) {
  form.reset();
  form.querySelector('input[name="id"]').value = "";
  const submitBtn = form.querySelector('button[type="submit"]');
  if (submitBtn) submitBtn.textContent = "Salvar";
}

function fillForm(form, obj) {
  Object.entries(obj).forEach(([key, value]) => {
    const field = form.querySelector(`[name="${key}"]`);
    if (!field) return;
    if (field.type === "checkbox") field.checked = !!value;
    else field.value = value ?? "";
  });
  const submitBtn = form.querySelector('button[type="submit"]');
  if (submitBtn) submitBtn.textContent = "Atualizar";
}

// ---------- Navegação por abas ----------

document.querySelectorAll(".tab-btn").forEach((btn) => {
  btn.addEventListener("click", () => {
    document.querySelectorAll(".tab-btn").forEach((b) => b.classList.remove("active"));
    document.querySelectorAll(".tab-panel").forEach((p) => p.classList.remove("active"));
    btn.classList.add("active");
    document.getElementById(`panel-${btn.dataset.tab}`).classList.add("active");
  });
});

document.querySelectorAll("[data-cancel-edit]").forEach((btn) => {
  btn.addEventListener("click", () => resetForm(btn.closest("form")));
});

// ======================================================================
// CAMPUS
// ======================================================================

const formCampus = document.getElementById("form-campus");
const listCampus = document.getElementById("list-campus");

async function loadCampi() {
  const campi = await api("/campi");
  renderCampi(campi);
  return campi;
}

function renderCampi(campi) {
  listCampus.innerHTML = "";
  if (campi.length === 0) {
    listCampus.innerHTML = `<tr class="empty-row"><td colspan="4">Nenhum campus cadastrado ainda.</td></tr>`;
    return;
  }
  campi.forEach((c) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td>${escapeHtml(c.nome)}</td>
      <td>${escapeHtml(c.cidade || "—")}</td>
      <td>${badge(c.ativo ? "Ativo" : "Inativo", c.ativo ? "success" : "neutral")}</td>
      <td class="actions">
        <button class="btn-icon" data-edit="${c.id}" title="Editar">${ICON_EDIT}</button>
        <button class="btn-icon danger" data-delete="${c.id}" title="Excluir">${ICON_DELETE}</button>
      </td>`;
    listCampus.appendChild(tr);
  });

  listCampus.querySelectorAll("[data-edit]").forEach((b) =>
    b.addEventListener("click", () => {
      const c = campi.find((x) => x.id == b.dataset.edit);
      fillForm(formCampus, c);
    })
  );
  listCampus.querySelectorAll("[data-delete]").forEach((b) =>
    b.addEventListener("click", async () => {
      if (!confirm("Excluir este campus? Só é possível se não houver prédios vinculados.")) return;
      try {
        await api(`/campi/${b.dataset.delete}`, { method: "DELETE" });
        toast("Campus excluído.");
        await loadCampi();
      } catch (e) {
        toast(e.message, "error");
      }
    })
  );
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
    resetForm(formCampus);
    await loadCampi();
    await populateCampusSelects();
  } catch (e2) {
    toast(e2.message, "error");
  }
});

async function populateCampusSelects() {
  const campi = await api("/campi");
  const select = document.querySelector('#form-predio select[name="campusId"]');
  const current = select.value;
  select.innerHTML = campi.map((c) => `<option value="${c.id}">${escapeHtml(c.nome)}</option>`).join("");
  if (current) select.value = current;
}

// ======================================================================
// PREDIOS
// ======================================================================

const formPredio = document.getElementById("form-predio");
const listPredios = document.getElementById("list-predios");

async function loadPredios() {
  const predios = await api("/predios");
  renderPredios(predios);
  return predios;
}

function renderPredios(predios) {
  listPredios.innerHTML = "";
  if (predios.length === 0) {
    listPredios.innerHTML = `<tr class="empty-row"><td colspan="4">Nenhum prédio cadastrado ainda.</td></tr>`;
    return;
  }
  predios.forEach((p) => {
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td>${escapeHtml(p.nome)}</td>
      <td>${escapeHtml(p.campusNome)}</td>
      <td>${badge(p.ativo ? "Ativo" : "Inativo", p.ativo ? "success" : "neutral")}</td>
      <td class="actions">
        <button class="btn-icon" data-edit="${p.id}" title="Editar">${ICON_EDIT}</button>
        <button class="btn-icon danger" data-delete="${p.id}" title="Excluir">${ICON_DELETE}</button>
      </td>`;
    listPredios.appendChild(tr);
  });

  listPredios.querySelectorAll("[data-edit]").forEach((b) =>
    b.addEventListener("click", () => {
      const p = predios.find((x) => x.id == b.dataset.edit);
      fillForm(formPredio, p);
    })
  );
  listPredios.querySelectorAll("[data-delete]").forEach((b) =>
    b.addEventListener("click", async () => {
      if (!confirm("Excluir este prédio? Só é possível se não houver espaços vinculados.")) return;
      try {
        await api(`/predios/${b.dataset.delete}`, { method: "DELETE" });
        toast("Prédio excluído.");
        await loadPredios();
      } catch (e) {
        toast(e.message, "error");
      }
    })
  );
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
    resetForm(formPredio);
    await loadPredios();
    await populatePredioSelects();
  } catch (e2) {
    toast(e2.message, "error");
  }
});

async function populatePredioSelects() {
  const predios = await api("/predios");
  const select = document.querySelector('#form-espaco select[name="predioId"]');
  const current = select.value;
  select.innerHTML =
    `<option value="">Selecione...</option>` +
    predios.map((p) => `<option value="${p.id}">${escapeHtml(p.nome)} — ${escapeHtml(p.campusNome)}</option>`).join("");
  if (current) select.value = current;
}

// ======================================================================
// ESPACOS
// ======================================================================

const formEspaco = document.getElementById("form-espaco");
const listEspacos = document.getElementById("list-espacos");

function updateEspacoFieldVisibility() {
  const tipo = formEspaco.querySelector('[name="tipo"]').value;
  const fisicoGroup = formEspaco.querySelector('[data-group="fisico"]');
  const onlineGroup = formEspaco.querySelector('[data-group="online"]');
  fisicoGroup.style.display = tipo === "ONLINE" ? "none" : "block";
  onlineGroup.style.display = tipo === "FISICO" ? "none" : "block";
}

formEspaco.querySelector('[name="tipo"]').addEventListener("change", updateEspacoFieldVisibility);
updateEspacoFieldVisibility();

async function loadEspacos() {
  const espacos = await api("/espacos");
  renderEspacos(espacos);
  return espacos;
}

function renderEspacos(espacos) {
  listEspacos.innerHTML = "";
  if (espacos.length === 0) {
    listEspacos.innerHTML = `<tr class="empty-row"><td colspan="5">Nenhum espaço cadastrado ainda.</td></tr>`;
    return;
  }
  const tipoLabel = { FISICO: "Físico", ONLINE: "Online", HIBRIDO: "Híbrido" };
  const statusBadge = { ATIVO: "success", OCUPADO: "warning", INATIVO: "neutral" };
  espacos.forEach((e) => {
    const local = e.predioNome ? e.predioNome : e.plataformaOnline ? e.plataformaOnline : "—";
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td>${escapeHtml(e.nome)}</td>
      <td>${tipoLabel[e.tipo] || e.tipo}</td>
      <td>${escapeHtml(local)}</td>
      <td>${badge(e.statusExibicao, statusBadge[e.statusExibicao] || "neutral")}</td>
      <td class="actions">
        <button class="btn-icon" data-edit="${e.id}" title="Editar">${ICON_EDIT}</button>
        <button class="btn-icon danger" data-delete="${e.id}" title="Excluir">${ICON_DELETE}</button>
      </td>`;
    listEspacos.appendChild(tr);
  });

  listEspacos.querySelectorAll("[data-edit]").forEach((b) =>
    b.addEventListener("click", () => {
      const e = espacos.find((x) => x.id == b.dataset.edit);
      fillForm(formEspaco, { ...e, recursos: (e.recursos || []).join(", ") });
      updateEspacoFieldVisibility();
    })
  );
  listEspacos.querySelectorAll("[data-delete]").forEach((b) =>
    b.addEventListener("click", async () => {
      if (!confirm("Excluir este espaço?")) return;
      try {
        await api(`/espacos/${b.dataset.delete}`, { method: "DELETE" });
        toast("Espaço excluído.");
        await loadEspacos();
      } catch (e) {
        toast(e.message, "error");
      }
    })
  );
}

formEspaco.addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = formToObject(formEspaco);
  const id = data.id;
  delete data.id;
  data.recursos = data.recursos
    ? data.recursos.split(",").map((s) => s.trim()).filter((s) => s.length > 0)
    : [];
  if (data.capacidade === "") delete data.capacidade;
  if (!data.predioId) delete data.predioId;
  try {
    if (id) await api(`/espacos/${id}`, { method: "PUT", body: JSON.stringify(data) });
    else await api("/espacos", { method: "POST", body: JSON.stringify(data) });
    toast(id ? "Espaço atualizado." : "Espaço criado.");
    resetForm(formEspaco);
    updateEspacoFieldVisibility();
    await loadEspacos();
    await populateEspacoSelects();
  } catch (e2) {
    toast(e2.message, "error");
  }
});

async function populateEspacoSelects() {
  const espacos = await api("/espacos");
  const select = document.querySelector('#form-sessao select[name="espacoId"]');
  const current = select.value;
  select.innerHTML = espacos
    .map((e) => `<option value="${e.id}">${escapeHtml(e.nome)} (${e.tipo})</option>`)
    .join("");
  if (current) select.value = current;
}

// ======================================================================
// EVENTOS
// ======================================================================

const formEvento = document.getElementById("form-evento");
const listEventos = document.getElementById("list-eventos");

async function loadEventos() {
  const eventos = await api("/eventos");
  renderEventos(eventos);
  return eventos;
}

function renderEventos(eventos) {
  listEventos.innerHTML = "";
  if (eventos.length === 0) {
    listEventos.innerHTML = `<tr class="empty-row"><td colspan="4">Nenhum evento cadastrado ainda.</td></tr>`;
    return;
  }
  const statusBadge = { ABERTO: "success", ENCERRADO: "neutral", CANCELADO: "danger" };
  eventos.forEach((ev) => {
    const tr = document.createElement("tr");
    const statusHtml = badge(ev.statusExibicao, statusBadge[ev.statusExibicao] || "neutral");
    const tooltip = ev.motivoCancelamento
      ? ` <span title="${escapeHtml(ev.motivoCancelamento)}" style="cursor:help;color:var(--text-muted);">${ICON_INFO}</span>`
      : "";
    tr.innerHTML = `
      <td>${escapeHtml(ev.titulo)}</td>
      <td>${ev.dataInicio} — ${ev.dataFim}</td>
      <td>${statusHtml}${tooltip}</td>
      <td class="actions">
        <button class="btn-icon" data-edit="${ev.id}" title="Editar">${ICON_EDIT}</button>
        <button class="btn-icon danger" data-delete="${ev.id}" title="Excluir/Cancelar">${ICON_DELETE}</button>
      </td>`;
    listEventos.appendChild(tr);
  });

  listEventos.querySelectorAll("[data-edit]").forEach((b) =>
    b.addEventListener("click", () => {
      const ev = eventos.find((x) => x.id == b.dataset.edit);
      fillForm(formEvento, ev);
    })
  );
  listEventos.querySelectorAll("[data-delete]").forEach((b) =>
    b.addEventListener("click", async () => {
      if (!confirm("Excluir ou cancelar este evento?")) return;
      try {
        await api(`/eventos/${b.dataset.delete}`, { method: "DELETE" });
        toast("Evento excluído.");
        await loadEventos();
        return;
      } catch (e) {
        // Se a API pedir motivo (evento já tem sessão cadastrada), perguntamos e tentamos de novo.
        const motivo = prompt(
          e.message + "\n\nSe o evento já tem sessões cadastradas, informe o motivo do cancelamento:"
        );
        if (motivo === null) return;
        try {
          await api(`/eventos/${b.dataset.delete}?motivo=${encodeURIComponent(motivo)}`, { method: "DELETE" });
          toast("Evento cancelado.");
          await loadEventos();
        } catch (e2) {
          toast(e2.message, "error");
        }
      }
    })
  );
}

formEvento.addEventListener("submit", async (e) => {
  e.preventDefault();
  const data = formToObject(formEvento);
  const id = data.id;
  delete data.id;
  try {
    if (id) await api(`/eventos/${id}`, { method: "PUT", body: JSON.stringify(data) });
    else await api("/eventos", { method: "POST", body: JSON.stringify(data) });
    toast(id ? "Evento atualizado." : "Evento criado.");
    resetForm(formEvento);
    await loadEventos();
    await populateEventoSelect();
  } catch (e2) {
    toast(e2.message, "error");
  }
});

async function populateEventoSelect() {
  const eventos = await api("/eventos");
  const select = document.getElementById("sessao-evento-select");
  const current = select.value;
  select.innerHTML = eventos
    .map((ev) => `<option value="${ev.id}">${escapeHtml(ev.titulo)} (${ev.statusExibicao})</option>`)
    .join("");
  if (current) select.value = current;
  return eventos;
}

// ======================================================================
// SESSOES
// ======================================================================

const formSessao = document.getElementById("form-sessao");
const listSessoes = document.getElementById("list-sessoes");
const sessaoEventoSelect = document.getElementById("sessao-evento-select");

async function loadSessoes() {
  const eventoId = sessaoEventoSelect.value;
  if (!eventoId) {
    listSessoes.innerHTML = `<tr class="empty-row"><td colspan="4">Selecione um evento acima.</td></tr>`;
    return;
  }
  const sessoes = await api(`/sessoes?eventoId=${eventoId}`);
  renderSessoes(sessoes);
}

function renderSessoes(sessoes) {
  listSessoes.innerHTML = "";
  if (sessoes.length === 0) {
    listSessoes.innerHTML = `<tr class="empty-row"><td colspan="4">Nenhuma sessão cadastrada para este evento.</td></tr>`;
    return;
  }
  sessoes.forEach((s) => {
    const quando = `${s.dataInicio} ${s.horaInicio} — ${s.dataFim} ${s.horaFim}`;
    const tr = document.createElement("tr");
    tr.innerHTML = `
      <td>${escapeHtml(s.titulo)}</td>
      <td>${quando}</td>
      <td>${escapeHtml(s.espacoNome || "—")}</td>
      <td class="actions">
        <button class="btn-icon" data-edit="${s.id}" title="Editar">${ICON_EDIT}</button>
        <button class="btn-icon danger" data-delete="${s.id}" title="Excluir">${ICON_DELETE}</button>
      </td>`;
    listSessoes.appendChild(tr);
  });

  listSessoes.querySelectorAll("[data-edit]").forEach((b) =>
    b.addEventListener("click", () => {
      const s = sessoes.find((x) => x.id == b.dataset.edit);
      fillForm(formSessao, s);
    })
  );
  listSessoes.querySelectorAll("[data-delete]").forEach((b) =>
    b.addEventListener("click", async () => {
      if (!confirm("Excluir esta sessão?")) return;
      try {
        await api(`/sessoes/${b.dataset.delete}`, { method: "DELETE" });
        toast("Sessão excluída.");
        await loadSessoes();
      } catch (e) {
        toast(e.message, "error");
      }
    })
  );
}

sessaoEventoSelect.addEventListener("change", loadSessoes);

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
  try {
    if (id) await api(`/sessoes/${id}`, { method: "PUT", body: JSON.stringify(data) });
    else await api("/sessoes", { method: "POST", body: JSON.stringify(data) });
    toast(id ? "Sessão atualizada." : "Sessão criada.");
    resetForm(formSessao);
    await loadSessoes();
  } catch (e2) {
    toast(e2.message, "error");
  }
});

// ---------- Utils de renderização ----------

function badge(text, type) {
  return `<span class="badge badge-${type}">${escapeHtml(text)}</span>`;
}

function escapeHtml(str) {
  if (str === null || str === undefined) return "";
  return String(str)
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;");
}

// ---------- Inicialização ----------

async function init() {
  try {
    await loadCampi();
    await populateCampusSelects();
    await loadPredios();
    await populatePredioSelects();
    await loadEspacos();
    await populateEspacoSelects();
    await loadEventos();
    const eventos = await populateEventoSelect();
    if (eventos.length > 0) await loadSessoes();
    else listSessoes.innerHTML = `<tr class="empty-row"><td colspan="4">Cadastre um evento primeiro.</td></tr>`;
  } catch (e) {
    toast("Erro ao carregar dados iniciais: " + e.message, "error");
  }
}

init();
