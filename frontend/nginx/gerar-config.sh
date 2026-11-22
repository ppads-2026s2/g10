#!/bin/sh
# Roda na subida do contêiner (pasta /docker-entrypoint.d do nginx oficial).
# Troca o config.js de desenvolvimento por um que usa a API pelo próprio nginx (/api).
set -eu

if [ -z "${API_URL:-}" ]; then
    echo "ERRO: defina a variável API_URL com o endereço do backend (ex.: https://meu-backend.up.railway.app)" >&2
    exit 1
fi

cat > /usr/share/nginx/html/js/config.js <<EOF
// Gerado na subida do contêiner (frontend/nginx/gerar-config.sh).
window.APP_CONFIG = {
  apiBase: "/api",
  backendUrl: "${API_URL}",
};
EOF

echo "config.js gerado: API em ${API_URL}"
