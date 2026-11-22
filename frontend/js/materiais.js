// Materiais (slides, apostilas...) das sessões.
//   - organizador: Sessões → "Materiais" (enviar, baixar, excluir);
//   - inscrito confirmado: Minhas inscrições → "Materiais" (ver e baixar).
// Usa helpers do app.js (api, enviarArquivo, baixarArquivo, tamanhoArquivo, abrirJanela, toast).

const formMaterial = document.getElementById("form-material");
const materiaisLista = document.getElementById("materiais-lista");
let materiaisSessaoId = null;
let materiaisGestao = false;

/** gestao = true mostra o envio e a exclusão (organizador). */
async function abrirMateriais(sessaoId, titulo, gestao) {
  materiaisSessaoId = sessaoId;
  materiaisGestao = gestao;
  document.getElementById("materiais-titulo").textContent = `Materiais — ${titulo}`;
  document.getElementById("materiais-limite").textContent = "(até 20 MB: PDF, PowerPoint, Word, Excel, imagens ou ZIP)";
  formMaterial.hidden = !gestao;
  formMaterial.reset();
  await carregarMateriais();
  abrirJanela("dialog-materiais");
}

async function carregarMateriais() {
  const materiais = await api(`/materiais/sessoes/${materiaisSessaoId}`);
  if (materiais.length === 0) {
    materiaisLista.innerHTML = vazio(
      materiaisGestao ? "Nenhum material enviado para esta sessão." : "A organização ainda não compartilhou materiais desta sessão."
    );
    return;
  }
  materiaisLista.innerHTML = materiais
    .map(
      (m) => `
      <div class="material-item">
        <div>
          <strong>${escapeHtml(m.titulo)}</strong>
          <div class="texto-ajuda">${escapeHtml(m.nomeArquivo)} · ${tamanhoArquivo(m.tamanhoBytes)} · ${dataHoraBr(m.enviadoEm)}</div>
        </div>
        <div class="material-acoes">
          <button class="btn btn-primary btn-sm" data-baixar-material="${m.id}" data-nome="${escapeHtml(m.nomeArquivo)}">Baixar</button>
          ${materiaisGestao ? `<button class="btn-icon danger" data-excluir-material="${m.id}" title="Excluir">${ICON_DELETE}</button>` : ""}
        </div>
      </div>`
    )
    .join("");
}

formMaterial.addEventListener("submit", async (e) => {
  e.preventDefault();
  const botao = formMaterial.querySelector('button[type="submit"]');
  const arquivo = formMaterial.querySelector('[name="arquivo"]').files[0];
  if (!arquivo) return;
  if (arquivo.size > 20 * 1024 * 1024) {
    toast("Arquivo grande demais: o limite é 20 MB.", "error");
    return;
  }
  const dados = new FormData();
  dados.append("arquivo", arquivo);
  const titulo = formMaterial.querySelector('[name="titulo"]').value.trim();
  if (titulo) dados.append("titulo", titulo);

  botao.disabled = true;
  botao.textContent = "Enviando...";
  try {
    const material = await enviarArquivo(`/gestao/sessoes/${materiaisSessaoId}/materiais`, dados);
    toast(`"${material.titulo}" enviado.`);
    formMaterial.reset();
    await carregarMateriais();
  } catch (erro) {
    toast(erro.message, "error");
  } finally {
    botao.disabled = false;
    botao.textContent = "Enviar para os inscritos";
  }
});

materiaisLista.addEventListener("click", async (e) => {
  const baixar = e.target.closest("[data-baixar-material]");
  const excluir = e.target.closest("[data-excluir-material]");
  try {
    if (baixar) {
      baixar.disabled = true;
      await baixarArquivo(`/materiais/${baixar.dataset.baixarMaterial}/arquivo`, baixar.dataset.nome);
      baixar.disabled = false;
    } else if (excluir) {
      if (!confirm("Excluir este material? Os inscritos deixam de ter acesso a ele.")) return;
      await api(`/gestao/materiais/${excluir.dataset.excluirMaterial}`, { method: "DELETE" });
      toast("Material excluído.");
      await carregarMateriais();
    }
  } catch (erro) {
    toast(erro.message, "error");
    if (baixar) baixar.disabled = false;
  }
});
