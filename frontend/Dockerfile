# Front-end do Auditório Inteligente: arquivos estáticos servidos pelo nginx.
#
# Variáveis de ambiente:
#   API_URL  (obrigatória) endereço do backend, sem barra no final.
#            Ex.: https://auditorio-inteligente-local-production.up.railway.app
#   PORT     porta em que o nginx escuta (a Railway define sozinha; padrão 8080)
FROM nginx:1.27-alpine

ENV PORT=8080

# Configuração do nginx (o ${PORT} e o ${API_URL} são preenchidos na subida).
COPY nginx/default.conf.template /etc/nginx/templates/default.conf.template
# Gera o js/config.js com a API certa antes de o nginx subir.
COPY nginx/gerar-config.sh /docker-entrypoint.d/40-gerar-config.sh
RUN sed -i 's/\r$//' /docker-entrypoint.d/40-gerar-config.sh \
    && chmod +x /docker-entrypoint.d/40-gerar-config.sh \
    && rm -f /etc/nginx/conf.d/default.conf

COPY index.html verificar.html /usr/share/nginx/html/
COPY css /usr/share/nginx/html/css
COPY js /usr/share/nginx/html/js

EXPOSE 8080
