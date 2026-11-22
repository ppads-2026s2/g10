// Certificados:
//   - todos:       "Meus certificados" (baixar PDF e copiar o link de verificação);
//   - organizador: "Certificados" (lista por evento, baixar, revogar e emitir pendentes).
// A conferência pública pelo código fica em verificar.html (não precisa de login).
// Usa helpers do app.js (api, baixarArquivo, toast, badge, escapeHtml, cargaHoraria) e do
// inscricoes.js (dataBr, vazio, ROTULO_TIPO_SESSAO).

const ROTULO_TIPO_CERTIFICADO = { SESSAO: "Sessão", EVENTO: "Evento completo" };

function periodoCertificado(c) {
  return c.dataInicio === c.dataFim ? dataBr(c.dataInicio) : `${dataBr(c.dataInicio)} a ${dataBr(c.dataFim)}`;
}

/** Página de verificação deste front (abre sem login). */
function linkVerificacao(codigo) {
  return `${window.location.origin}${window.location.pathname.replace(/[^/]*$/, "")}verificar.html?codigo=${encodeURIComponent(codigo)}`;
}

function baixarCertificado(id, codigo) {
  return baixarArquivo(`/certificados/${id}/pdf`, `certificado-${codigo}.pdf`);
}

async function copiarTexto(texto) {
  try {
    await navigator.clipboard.writeText(texto);
    toast("Link copiado.");
  } catch (e) {
    prompt("Copie o link:", texto); // navegador sem acesso à área de transferência
  }
}

// ======================================================================
// MEUS CERTIFICADOS
// ======================================================================

const certificadosLista = document.getElementById("certificados-lista");

async function carregarMeusCertificados() {
  const certificados = await api("/certificados/meus");
  if (certificados.length === 0) {
    certificadosLista.innerHTML = vazio("Você ainda não tem certificados.");
    return;
  }
  certificadosLista.innerHTML = certificados.map(cartaoCertificado).join("");
}

function cartaoCertificado(c) {
  const titulo = c.tipo === "EVENTO" ? c.tituloEvento : c.tituloSessao;
  const subtitulo =
    c.tipo === "EVENTO"
      ? "Todas as sessões do evento"
      : `${ROTULO_TIPO_SESSAO[c.tipoSessao] || "Sessão"} · ${escapeHtml(c.tituloEvento)}`;
  const situacao = c.revogado
    ? badge("Revogado", "danger") +
      (c.motivoRevogacao ? `<div class="texto-ajuda">${escapeHtml(c.motivoRevogacao)}</div>` : "")
    : badge("Válido", "success");
  const acoes = c.revogado
    ? ""
    : `<button class="btn btn-primary btn-sm" data-baixar="${c.id}" data-codigo="${escapeHtml(c.codigo)}">Baixar PDF</button>
       <button class="btn btn-ghost btn-sm" data-copiar="${escapeHtml(c.codigo)}">Copiar link de verificação</button>`;
  return `
    <article class="card cartao-certificado ${c.revogado ? "revogado" : ""}">
      <div class="cartao-topo">
        <span class="cartao-evento">${ROTULO_TIPO_CERTIFICADO[c.tipo]}</span>
        <span>${situacao}</span>
      </div>
      <h3>${escapeHtml(titulo)}</h3>
      <p class="cartao-descricao">${subtitulo}</p>
      <ul class="cartao-info">
        <li><strong>Data:</strong> ${periodoCertificado(c)}</li>
        <li><strong>Carga horária:</strong> ${cargaHoraria(c.cargaHorariaMinutos)}</li>
        <li><strong>Código:</strong> <code>${escapeHtml(c.codigo)}</code></li>
      </ul>
      <div class="cartao-rodape"><span class="cartao-acao">${acoes}</span></div>
    </article>`;
}

certificadosLista.addEventListener("click", (e) => {
  const baixar = e.target.closest("[data-baixar]");
  const copiar = e.target.closest("[data-copiar]");
  if (baixar) {
    baixar.disabled = true;
    baixarCertificado(baixar.dataset.baixar, baixar.dataset.codigo)
      .catch((erro) => toast(erro.message, "error"))
      .finally(() => (baixar.disabled = false));
  } else if (copiar) {
    copiarTexto(linkVerificacao(copiar.dataset.copiar));
  }
});

document.getElementById("btn-atualizar-certificados").addEventListener("click", () =>
  carregarMeusCertificados().catch((e) => toast(e.message, "error"))
);

aoAbrirAba.certificados = carregarMeusCertificados;

// ======================================================================
// GESTÃO DE CERTIFICADOS (organizador)
// ======================================================================

const gestaoCertEvento = document.getElementById("gestao-cert-evento");
const gestaoCertLista = document.getElementById("gestao-cert-lista");

async function abrirGestaoCertificados() {
  const eventos = await api("/eventos");
  const atual = gestaoCertEvento.value;
  gestaoCertEvento.innerHTML = eventos.length
    ? eventos.map((ev) => `<option value="${ev.id}">${escapeHtml(ev.titulo)}</option>`).join("")
    : `<option value="">Nenhum evento cadastrado</option>`;
  if (atual && eventos.some((ev) => String(ev.id) === atual)) gestaoCertEvento.value = atual;
  await carregarCertificadosDoEvento();
}

async function carregarCertificadosDoEvento() {
  const eventoId = gestaoCertEvento.value;
  if (!eventoId) {
    gestaoCertLista.innerHTML = `<tr class="empty-row"><td colspan="6">Cadastre um evento primeiro.</td></tr>`;
    return;
  }
  const certificados = await api(`/gestao/eventos/${eventoId}/certificados`);
  if (certificados.length === 0) {
    gestaoCertLista.innerHTML = `<tr class="empty-row"><td colspan="6">Nenhum certificado emitido para este evento.</td></tr>`;
    return;
  }
  gestaoCertLista.innerHTML = certificados
    .map(
      (c) => `
      <tr>
        <td>${escapeHtml(c.nomeParticipante)}<div class="texto-ajuda">${escapeHtml(c.emailParticipante)}</div></td>
        <td>${c.tipo === "EVENTO" ? "<strong>Evento completo</strong>" : escapeHtml(c.tituloSessao)}
          <div class="texto-ajuda">${periodoCertificado(c)}</div></td>
        <td class="num">${cargaHoraria(c.cargaHorariaMinutos)}</td>
        <td><code>${escapeHtml(c.codigo)}</code></td>
        <td>${c.revogado ? badge("Revogado", "danger") : badge("Válido", "success")}${
          c.motivoRevogacao ? `<div class="texto-ajuda">${escapeHtml(c.motivoRevogacao)}</div>` : ""
        }</td>
        <td class="actions">${
          c.revogado
            ? ""
            : `<button class="btn btn-ghost btn-sm" data-baixar="${c.id}" data-codigo="${escapeHtml(c.codigo)}">PDF</button>
               <button class="btn btn-ghost btn-sm" data-revogar="${c.id}">Revogar</button>`
        }</td>
      </tr>`
    )
    .join("");
}

gestaoCertEvento.addEventListener("change", () => carregarCertificadosDoEvento().catch((e) => toast(e.message, "error")));

gestaoCertLista.addEventListener("click", async (e) => {
  const baixar = e.target.closest("[data-baixar]");
  const revogar = e.target.closest("[data-revogar]");
  try {
    if (baixar) {
      await baixarCertificado(baixar.dataset.baixar, baixar.dataset.codigo);
    } else if (revogar) {
      const motivo = prompt("Motivo da revogação (a pessoa perde o certificado e ele aparece como revogado na verificação):");
      if (!motivo || !motivo.trim()) return;
      await api(`/gestao/certificados/${revogar.dataset.revogar}/revogar`, {
        method: "POST",
        body: JSON.stringify({ motivo: motivo.trim() }),
      });
      toast("Certificado revogado.");
      await carregarCertificadosDoEvento();
    }
  } catch (erro) {
    toast(erro.message, "error");
  }
});

document.getElementById("btn-emitir-pendentes").addEventListener("click", async (e) => {
  const botao = e.currentTarget;
  botao.disabled = true;
  try {
    const r = await api("/gestao/certificados/emitir-pendentes", { method: "POST" });
    const total = r.certificadosDeSessao + r.certificadosDeEvento;
    toast(
      total === 0 && r.falhas === 0
        ? "Nada pendente: tudo o que já podia ser emitido foi emitido."
        : `Emitidos: ${r.certificadosDeSessao} de sessão e ${r.certificadosDeEvento} de evento` +
            (r.falhas ? ` (${r.falhas} falha(s) — veja o log do servidor).` : "."),
      r.falhas ? "warning" : "success"
    );
    await carregarCertificadosDoEvento();
  } catch (erro) {
    toast(erro.message, "error");
  } finally {
    botao.disabled = false;
  }
});

aoAbrirAba["gestao-certificados"] = abrirGestaoCertificados;
