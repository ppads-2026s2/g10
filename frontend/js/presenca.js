// Presença nas sessões:
//   - aluno:      mostra o QR Code da inscrição (Minhas inscrições → "QR Code");
//   - assistente: lê o QR Code pela câmera (Porta do evento → "Ler QR Code de presença")
//                 ou marca pela lista de chamada (botão "Lista de chamada" em cada sessão).
// Usa helpers do app.js (api, toast, badge, escapeHtml, abrirJanela) e do inscricoes.js
// (quandoSessao, dataBr, hora, horaDe, carregarPorta, carregarMinhas).
//
// A câmera só funciona em HTTPS (ou em localhost). Sem câmera, dá para digitar o código.

// ======================================================================
// QR CODE DO ALUNO
// ======================================================================

const qrConteudo = document.getElementById("qr-conteudo");

async function mostrarQrCode(inscricaoId) {
  const checkin = await api(`/inscricoes/${inscricaoId}/checkin`);
  if (checkin.presente) {
    qrConteudo.innerHTML = `
      <p>${badge(`Presença registrada às ${horaDe(checkin.presenteEm)}`, "success")}</p>
      <p class="texto-ajuda">${escapeHtml(checkin.sessaoTitulo)} — ${escapeHtml(checkin.eventoTitulo)}</p>`;
    abrirJanela("dialog-qr");
    return;
  }

  qrConteudo.innerHTML = `
    <p><strong>${escapeHtml(checkin.sessaoTitulo)}</strong><br />
      <span class="texto-ajuda">${escapeHtml(checkin.eventoTitulo)} · ${dataBr(checkin.dataInicio)} às ${hora(checkin.horaInicio)}</span></p>
    <div id="qr-imagem" class="qr-imagem"></div>
    <p class="texto-ajuda">Mostre este código na entrada. Se a câmera do assistente não ler, ele pode digitar:</p>
    <p class="qr-codigo">${escapeHtml(checkin.codigo)}</p>`;
  abrirJanela("dialog-qr");

  // eslint-disable-next-line no-undef -- QRCode vem de js/vendor/qrcode.min.js
  new QRCode(document.getElementById("qr-imagem"), {
    text: checkin.codigo,
    width: 240,
    height: 240,
    correctLevel: QRCode.CorrectLevel.M,
  });
}

// Ao fechar o QR, atualiza a lista (a presença pode ter sido registrada enquanto ele estava aberto).
aoFecharJanela["dialog-qr"] = () => {
  if (typeof carregarMinhas === "function" && document.getElementById("panel-minhas").classList.contains("active")) {
    carregarMinhas().catch(() => {});
  }
};

// ======================================================================
// LEITOR DE QR CODE (assistente / organizador)
// ======================================================================

const leitorResultado = document.getElementById("leitor-resultado");
const formCodigoManual = document.getElementById("form-codigo-manual");
let leitor = null; // instância do Html5Qrcode enquanto a câmera estiver ligada
let enviandoCodigo = false;
let ultimoCodigo = { valor: null, em: 0 };

document.getElementById("btn-ler-qr").addEventListener("click", abrirLeitor);

async function abrirLeitor() {
  leitorResultado.hidden = true;
  formCodigoManual.reset();
  abrirJanela("dialog-leitor");

  if (!window.isSecureContext) {
    mostrarResultadoLeitura("A câmera só funciona com o site em HTTPS. Use o campo abaixo para digitar o código.", "warning");
    return;
  }
  try {
    // eslint-disable-next-line no-undef -- Html5Qrcode vem de js/vendor/html5-qrcode.min.js
    leitor = new Html5Qrcode("leitor-camera");
    await leitor.start(
      { facingMode: "environment" }, // câmera traseira do celular
      { fps: 10, qrbox: { width: 240, height: 240 } },
      aoLerCodigo,
      () => {} // nenhum QR no quadro: normal, ignora
    );
  } catch (erro) {
    leitor = null;
    mostrarResultadoLeitura(
      "Não foi possível abrir a câmera (" + (erro.message || erro) + "). Confira a permissão do navegador ou digite o código.",
      "warning"
    );
  }
}

async function desligarCamera() {
  if (!leitor) return;
  const atual = leitor;
  leitor = null;
  try {
    if (atual.isScanning) await atual.stop();
    atual.clear();
  } catch (e) {
    // já estava desligada
  }
}

aoFecharJanela["dialog-leitor"] = () => {
  desligarCamera();
  if (document.getElementById("panel-porta").classList.contains("active")) {
    carregarPorta().catch(() => {});
  }
};

function aoLerCodigo(texto) {
  // A câmera lê o mesmo QR várias vezes por segundo: ignora repetições por alguns segundos.
  const agora = Date.now();
  if (enviandoCodigo || (texto === ultimoCodigo.valor && agora - ultimoCodigo.em < 4000)) return;
  ultimoCodigo = { valor: texto, em: agora };
  registrarPresencaPorCodigo(texto);
}

formCodigoManual.addEventListener("submit", (e) => {
  e.preventDefault();
  const codigo = formCodigoManual.querySelector('[name="codigo"]').value.trim();
  if (!codigo) return;
  registrarPresencaPorCodigo(codigo).then((ok) => {
    if (ok) formCodigoManual.reset();
  });
});

async function registrarPresencaPorCodigo(codigo) {
  enviandoCodigo = true;
  try {
    const inscricao = await api("/assistente/presencas", {
      method: "POST",
      body: JSON.stringify({ codigo }),
    });
    mostrarResultadoLeitura(`✔ ${inscricao.nome} — presença registrada em "${inscricao.sessaoTitulo}".`, "success");
    if (navigator.vibrate) navigator.vibrate(120);
    return true;
  } catch (erro) {
    mostrarResultadoLeitura("✖ " + erro.message, "danger");
    if (navigator.vibrate) navigator.vibrate([80, 60, 80]);
    return false;
  } finally {
    enviandoCodigo = false;
  }
}

function mostrarResultadoLeitura(texto, tipo) {
  leitorResultado.className = `leitor-resultado leitor-${tipo}`;
  leitorResultado.textContent = texto;
  leitorResultado.hidden = false;
}

// ======================================================================
// LISTA DE CHAMADA (assistente / organizador)
// ======================================================================

const chamadaLista = document.getElementById("chamada-lista");
const chamadaBusca = document.getElementById("chamada-busca");
const chamadaResumo = document.getElementById("chamada-resumo");
let chamadaSessaoId = null;
let chamadaCache = [];

async function abrirChamada(sessaoId, titulo) {
  chamadaSessaoId = sessaoId;
  chamadaBusca.value = "";
  document.getElementById("chamada-titulo").textContent = `Lista de chamada — ${titulo}`;
  await carregarChamada();
  abrirJanela("dialog-chamada");
  chamadaBusca.focus();
}

async function carregarChamada() {
  chamadaCache = await api(`/assistente/sessoes/${chamadaSessaoId}/chamada`);
  renderChamada();
}

function renderChamada() {
  const presentes = chamadaCache.filter((i) => i.presente).length;
  chamadaResumo.textContent = `${presentes} de ${chamadaCache.length} inscrito(s) confirmado(s) com presença.`;

  const busca = chamadaBusca.value.trim().toLowerCase();
  const itens = chamadaCache.filter(
    (i) => !busca || i.nome.toLowerCase().includes(busca) || (i.email || "").toLowerCase().includes(busca)
  );
  if (itens.length === 0) {
    chamadaLista.innerHTML = vazio(chamadaCache.length ? "Ninguém encontrado com essa busca." : "Nenhum inscrito confirmado nesta sessão.");
    return;
  }
  chamadaLista.innerHTML = itens
    .map(
      (i) => `
      <div class="chamada-item ${i.presente ? "presente" : ""}">
        <div>
          <strong>${escapeHtml(i.nome)}</strong>${i.extra ? ' <span class="texto-ajuda">(extra)</span>' : ""}
          <div class="texto-ajuda">${escapeHtml(i.email)}</div>
        </div>
        <div>${
          i.presente
            ? badge(`Presente · ${horaDe(i.presenteEm)}`, "success")
            : i.temConta
              ? `<button class="btn btn-primary btn-sm" data-presenca="${i.inscricaoId}">Marcar presença</button>`
              : '<span class="texto-ajuda">sem conta</span>'
        }</div>
      </div>`
    )
    .join("");
}

chamadaBusca.addEventListener("input", renderChamada);

chamadaLista.addEventListener("click", async (e) => {
  const botao = e.target.closest("[data-presenca]");
  if (!botao) return;
  botao.disabled = true;
  try {
    const inscricao = await api(`/assistente/inscricoes/${botao.dataset.presenca}/presenca`, { method: "POST" });
    toast(`Presença de ${inscricao.nome} registrada.`);
    // Atualiza só a linha na memória: não perde a busca nem a posição da lista.
    const item = chamadaCache.find((i) => i.inscricaoId === inscricao.inscricaoId);
    if (item) Object.assign(item, inscricao);
    renderChamada();
  } catch (erro) {
    toast(erro.message, "error");
    botao.disabled = false;
  }
});

aoFecharJanela["dialog-chamada"] = () => {
  if (document.getElementById("panel-porta").classList.contains("active")) {
    carregarPorta().catch(() => {});
  } else if (document.getElementById("panel-dashboard").classList.contains("active")) {
    carregarDashboard().catch(() => {});
  }
};
