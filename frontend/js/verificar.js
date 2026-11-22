// Página pública de verificação (verificar.html?codigo=XXXX-XXXX-XXXX). Não precisa de login.
// Independente dos outros scripts: só usa o config.js.

const API_VERIFICAR = ((window.APP_CONFIG || {}).apiBase || "/api").replace(/\/$/, "");
const formVerificar = document.getElementById("form-verificar");
const resultado = document.getElementById("verificar-resultado");

function escapar(texto) {
  return String(texto ?? "")
    .replace(/&/g, "&amp;")
    .replace(/</g, "&lt;")
    .replace(/>/g, "&gt;")
    .replace(/"/g, "&quot;")
    .replace(/'/g, "&#39;");
}

function dataBr(iso) {
  if (!iso) return "";
  const [a, m, d] = iso.split("-");
  return `${d}/${m}/${a}`;
}

function carga(minutos) {
  const h = Math.floor(minutos / 60);
  const m = minutos % 60;
  if (h === 0) return `${m} minutos`;
  return (h === 1 ? "1 hora" : `${h} horas`) + (m ? ` e ${m} minutos` : "");
}

async function verificar(codigo) {
  resultado.hidden = false;
  resultado.className = "verificar-resultado";
  resultado.textContent = "Verificando...";
  try {
    const res = await fetch(`${API_VERIFICAR}/certificados/verificar/${encodeURIComponent(codigo.trim())}`);
    const corpo = await res.json().catch(() => null);
    if (!res.ok) {
      resultado.className = "verificar-resultado verificar-invalido";
      resultado.textContent = (corpo && corpo.mensagem) || `Não foi possível verificar (erro ${res.status}).`;
      return;
    }
    const c = corpo;
    const periodo = c.dataInicio === c.dataFim ? dataBr(c.dataInicio) : `${dataBr(c.dataInicio)} a ${dataBr(c.dataFim)}`;
    resultado.className = `verificar-resultado ${c.valido ? "verificar-valido" : "verificar-invalido"}`;
    resultado.innerHTML = `
      <p class="verificar-situacao">${c.valido ? "✔" : "✖"} ${escapar(c.situacao)}</p>
      <ul class="cartao-info">
        <li><strong>Participante:</strong> ${escapar(c.nomeParticipante)}</li>
        <li><strong>${c.tipo === "EVENTO" ? "Evento (todas as sessões)" : "Sessão"}:</strong>
          ${escapar(c.tipo === "EVENTO" ? c.tituloEvento : c.tituloSessao)}</li>
        ${c.tipo === "SESSAO" ? `<li><strong>Evento:</strong> ${escapar(c.tituloEvento)}</li>` : ""}
        <li><strong>Data:</strong> ${periodo}</li>
        <li><strong>Carga horária:</strong> ${carga(c.cargaHorariaMinutos)}</li>
        <li><strong>Código:</strong> <code>${escapar(c.codigo)}</code></li>
      </ul>`;
  } catch (e) {
    resultado.className = "verificar-resultado verificar-invalido";
    resultado.textContent = "Não foi possível falar com o servidor. Tente de novo em instantes.";
  }
}

formVerificar.addEventListener("submit", (e) => {
  e.preventDefault();
  const codigo = formVerificar.querySelector('[name="codigo"]').value;
  history.replaceState(null, "", `?codigo=${encodeURIComponent(codigo.trim())}`);
  verificar(codigo);
});

// Link com o código (vindo do "Copiar link de verificação"): já verifica ao abrir.
const codigoDaUrl = new URLSearchParams(window.location.search).get("codigo");
if (codigoDaUrl) {
  formVerificar.querySelector('[name="codigo"]').value = codigoDaUrl;
  verificar(codigoDaUrl);
}
