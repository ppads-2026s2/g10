// Login (senha e Microsoft), cadastro, troca de senha e inicialização por papel.
// Carregado por último: usa api(), toast(), abrirAba() e iniciarCadastros() do app.js
// e atualizarSino() do inscricoes.js.
//
// Login Microsoft com o front em outro domínio: no backend, FRONTEND_URL precisa ser o
// endereço deste front, para o backend devolver o usuário para cá com o token.

let usuarioAtual = null;
let intervaloSino = null;

const telaLogin = document.getElementById("tela-login");
const telaApp = document.getElementById("app");
const formLogin = document.getElementById("form-login");
const formCadastro = document.getElementById("form-cadastro");

function salvarToken(token) {
  try {
    localStorage.setItem(CHAVE_TOKEN, token);
  } catch (e) {
    // navegador bloqueando armazenamento: o login vale só enquanto a página estiver aberta
  }
}

function apagarToken() {
  try {
    localStorage.removeItem(CHAVE_TOKEN);
  } catch (e) {
    // ignore
  }
}

// ---------- Telas ----------

function mostrarLogin() {
  telaApp.hidden = true;
  telaLogin.hidden = false;
}

async function entrarNoSistema(usuario) {
  usuarioAtual = usuario;
  telaLogin.hidden = true;
  telaApp.hidden = false;

  document.getElementById("usuario-nome").textContent = usuario.nome;
  document.getElementById("usuario-papel").innerHTML = badge(ROTULO_PAPEL[usuario.papel], "neutral");

  // Cada aba diz quais papéis podem vê-la (data-papeis no index.html).
  // Isso só esconde botões: quem realmente barra o acesso é a API (SecurityConfig).
  let primeira = null;
  document.querySelectorAll(".tab-btn").forEach((btn) => {
    const permitida = btn.dataset.papeis.split(" ").includes(usuario.papel);
    btn.hidden = !permitida;
    if (permitida && !primeira) primeira = btn.dataset.tab;
  });

  if (usuario.papel === "ORGANIZADOR") {
    await iniciarCadastros();
  }
  abrirAba(usuario.papel === "ASSISTENTE" ? "porta" : primeira);

  await atualizarSino();
  clearInterval(intervaloSino);
  intervaloSino = setInterval(atualizarSino, 60000);
}

function sairDoSistema(mensagem) {
  apagarToken();
  usuarioAtual = null;
  clearInterval(intervaloSino);
  mostrarLogin();
  if (mensagem) toast(mensagem, "error");
}

// ---------- Login e cadastro ----------

document.querySelectorAll("[data-login-aba]").forEach((botao) => {
  botao.addEventListener("click", () => {
    const aba = botao.dataset.loginAba;
    document.querySelectorAll("[data-login-aba]").forEach((b) => b.classList.toggle("active", b === botao));
    formLogin.hidden = aba !== "entrar";
    formCadastro.hidden = aba !== "cadastro";
  });
});

formLogin.addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const resposta = await api("/auth/login", { method: "POST", body: JSON.stringify(formToObject(formLogin)) });
    salvarToken(resposta.token);
    formLogin.reset();
    await entrarNoSistema(resposta.usuario);
  } catch (erro) {
    toast(erro.message, "error");
  }
});

formCadastro.addEventListener("submit", async (e) => {
  e.preventDefault();
  try {
    const resposta = await api("/auth/cadastro", { method: "POST", body: JSON.stringify(formToObject(formCadastro)) });
    salvarToken(resposta.token);
    formCadastro.reset();
    toast("Conta criada! Bem-vindo(a).");
    await entrarNoSistema(resposta.usuario);
  } catch (erro) {
    toast(erro.message, "error");
  }
});

document.getElementById("btn-sair").addEventListener("click", () => sairDoSistema());

document.getElementById("btn-trocar-senha").addEventListener("click", async () => {
  const senhaAtual = prompt("Senha atual (deixe em branco se você só entra com Microsoft):");
  if (senhaAtual === null) return;
  const novaSenha = prompt("Nova senha (mínimo 6 caracteres):");
  if (!novaSenha) return;
  try {
    await api("/auth/senha", { method: "PUT", body: JSON.stringify({ senhaAtual, novaSenha }) });
    toast("Senha alterada.");
  } catch (erro) {
    toast(erro.message, "error");
  }
});

// ---------- Login Microsoft ----------

async function configurarBotaoMicrosoft() {
  try {
    const config = await api("/auth/microsoft");
    if (config.habilitado) {
      // A API devolve um caminho do backend (/oauth2/...), que fica no domínio do backend.
      document.getElementById("btn-microsoft").href = urlDoBackend(config.url);
      document.getElementById("bloco-microsoft").hidden = false;
    }
  } catch (e) {
    // sem login Microsoft configurado: segue só com e-mail e senha
  }
}

// Volta do login Microsoft: o servidor manda o token (ou o erro) depois do "#" do endereço.
function lerRetornoMicrosoft() {
  const hash = window.location.hash;
  if (!hash.startsWith("#login-microsoft=") && !hash.startsWith("#login-erro=")) return;
  history.replaceState(null, "", window.location.pathname); // tira o token da barra de endereço
  const [chave, valor] = hash.substring(1).split("=");
  const texto = decodeURIComponent(valor || "");
  if (chave === "login-microsoft") salvarToken(texto);
  else toast(texto, "error");
}

// ---------- Inicialização ----------

async function iniciar() {
  lerRetornoMicrosoft();
  await configurarBotaoMicrosoft();
  if (!lerToken()) {
    mostrarLogin();
    return;
  }
  try {
    // Renova o token: traz o papel atual (caso um organizador tenha mudado) e estende a validade.
    const resposta = await api("/auth/renovar", { method: "POST" });
    salvarToken(resposta.token);
    await entrarNoSistema(resposta.usuario);
  } catch (e) {
    sairDoSistema();
  }
}

iniciar();
