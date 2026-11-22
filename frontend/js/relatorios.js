// Relatórios para baixar (organizador): resumo do evento (PDF), inscrições e certificados (CSV)
// e presença por sessão (CSV e lista em PDF para imprimir).
// Usa helpers do app.js (api, baixarArquivo, toast, escapeHtml) e do inscricoes.js (quandoSessao, vazio).

const relatorioEvento = document.getElementById("relatorio-evento");
const relatorioSessoes = document.getElementById("relatorio-sessoes");

async function abrirRelatorios() {
  const eventos = await api("/eventos");
  const atual = relatorioEvento.value;
  relatorioEvento.innerHTML = eventos.length
    ? eventos.map((ev) => `<option value="${ev.id}">${escapeHtml(ev.titulo)}</option>`).join("")
    : `<option value="">Nenhum evento cadastrado</option>`;
  if (atual && eventos.some((ev) => String(ev.id) === atual)) relatorioEvento.value = atual;
  await carregarSessoesDoRelatorio();
}

async function carregarSessoesDoRelatorio() {
  const eventoId = relatorioEvento.value;
  if (!eventoId) {
    relatorioSessoes.innerHTML = `<tr class="empty-row"><td colspan="3">Cadastre um evento primeiro.</td></tr>`;
    return;
  }
  const sessoes = await api(`/sessoes?eventoId=${eventoId}`);
  if (sessoes.length === 0) {
    relatorioSessoes.innerHTML = `<tr class="empty-row"><td colspan="3">Evento sem sessões.</td></tr>`;
    return;
  }
  relatorioSessoes.innerHTML = sessoes
    .map(
      (s) => `
      <tr>
        <td>${escapeHtml(s.titulo)}</td>
        <td>${quandoSessao(s)}</td>
        <td class="actions">
          <button class="btn btn-ghost btn-sm" data-relatorio-sessao="${s.id}" data-formato="pdf">Lista (PDF)</button>
          <button class="btn btn-ghost btn-sm" data-relatorio-sessao="${s.id}" data-formato="csv">Planilha (CSV)</button>
        </td>
      </tr>`
    )
    .join("");
}

async function baixarRelatorio(botao, caminho, nomePadrao) {
  botao.disabled = true;
  try {
    await baixarArquivo(caminho, nomePadrao);
  } catch (erro) {
    toast(erro.message, "error");
  } finally {
    botao.disabled = false;
  }
}

document.querySelectorAll("[data-relatorio]").forEach((botao) =>
  botao.addEventListener("click", () => {
    const eventoId = relatorioEvento.value;
    if (!eventoId) return;
    const arquivo = botao.dataset.relatorio; // "resumo.pdf", "inscricoes.csv"...
    baixarRelatorio(botao, `/gestao/relatorios/eventos/${eventoId}/${arquivo}`, `evento-${eventoId}-${arquivo}`);
  })
);

relatorioSessoes.addEventListener("click", (e) => {
  const botao = e.target.closest("[data-relatorio-sessao]");
  if (!botao) return;
  const sessaoId = botao.dataset.relatorioSessao;
  const formato = botao.dataset.formato;
  baixarRelatorio(botao, `/gestao/relatorios/sessoes/${sessaoId}/presenca.${formato}`, `presenca-sessao-${sessaoId}.${formato}`);
});

relatorioEvento.addEventListener("change", () => carregarSessoesDoRelatorio().catch((e) => toast(e.message, "error")));

aoAbrirAba.relatorios = abrirRelatorios;
