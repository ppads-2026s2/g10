// Configuração do front-end.
//
// Este arquivo vale para rodar no computador (ver frontend/README.md): o front chama a API
// direto em http://localhost:8080.
//
// No deploy (Dockerfile), ele é SUBSTITUÍDO na subida do contêiner por um que usa
// apiBase "/api": o nginx do front repassa /api para o backend (variável API_URL).
window.APP_CONFIG = {
  // Onde estão as rotas /api (com o /api no final).
  apiBase: "http://localhost:8080/api",
  // Endereço do backend, usado só para o botão "Entrar com Microsoft".
  backendUrl: "http://localhost:8080",
};
