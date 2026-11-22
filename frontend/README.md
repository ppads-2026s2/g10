# Front-end — Auditório Inteligente

HTML, CSS e JavaScript puros, sem etapa de build. Baseado no front da branch `main`
(`backend/src/main/resources/static`), separado do backend e com as telas novas de presença e
certificados.

## Estrutura

```
frontend/
├── index.html              sistema (login + todas as telas)
├── verificar.html          página pública: conferir um certificado pelo código
├── css/style.css
├── js/
│   ├── config.js           endereço da API (trocado automaticamente no deploy)
│   ├── app.js              helpers + cadastros (campus, prédios, espaços, eventos, sessões)
│   ├── inscricoes.js       catálogo, minhas inscrições, dashboard, porta do evento, usuários, notificações
│   ├── presenca.js         QR Code do aluno, leitor de QR Code, lista de chamada
│   ├── certificados.js     meus certificados, gestão de certificados
│   ├── materiais.js        materiais (slides) das sessões: enviar, baixar, excluir
│   ├── relatorios.js       aba Relatórios (PDF e CSV)
│   ├── auth.js             login, cadastro, login Microsoft
│   ├── verificar.js        script da verificar.html
│   └── vendor/             qrcodejs 1.0.0 (MIT) e html5-qrcode 2.3.8 (Apache-2.0)
├── nginx/                  configuração do servidor usado no deploy
└── Dockerfile
```

## Telas por papel

| Tela | Participante | Assistente | Organizador |
|---|:-:|:-:|:-:|
| Catálogo, Minhas inscrições (com **QR Code** e **Materiais**), Meus certificados, Notificações | ✅ | ✅ | ✅ |
| Porta do evento: **ler QR Code**, **lista de chamada**, extras | | ✅ | ✅ |
| Dashboard (com presenças), Certificados (lista, revogar, emitir), **Relatórios**, cadastros, **materiais das sessões** (Sessões → Materiais), usuários | | | ✅ |
| `verificar.html` (sem login) | qualquer pessoa |||

## Rodar no computador

1. Suba o backend (porta 8080).
2. Sirva esta pasta com qualquer servidor estático. Por exemplo, dentro de `frontend/`:
   ```bash
   python -m http.server 5500
   ```
3. Abra http://localhost:5500

O `js/config.js` já aponta para `http://localhost:8080/api`. O backend libera chamadas de outras
origens por padrão (`CORS_ORIGENS=*`).

A câmera do leitor de QR Code só funciona em **HTTPS** ou em `localhost`. Pelo IP da máquina na
rede (ex.: `http://192.168.0.10:5500`, para testar no celular), use o campo de digitar o código.

## Deploy na Railway (serviço separado do backend)

1. No mesmo projeto da Railway: **+ New → GitHub Repo** → o mesmo repositório do backend.
2. No serviço novo, **Settings → Source → Root Directory**: `/frontend`
   (assim a Railway usa o `frontend/Dockerfile`).
3. **Variables** do serviço do front:

   | Variável | Valor |
   |---|---|
   | `API_URL` | endereço do backend, **sem barra no final**. Ex.: `https://auditorio-inteligente-local-production.up.railway.app` |

4. **Settings → Networking → Generate Domain**, porta **8080**.
5. **Variables** do serviço do **backend** (depois de gerar o domínio do front):

   | Variável | Valor |
   |---|---|
   | `APP_URL` | endereço do front. Vai nos e-mails e no link de verificação impresso no certificado |
   | `FRONTEND_URL` | endereço do front (para onde o login Microsoft devolve o usuário) |
   | `CORS_ORIGENS` | endereço do front (opcional; o padrão `*` também funciona) |

O nginx do front repassa tudo o que começa com `/api/` para o backend. Por isso o navegador
conversa só com o domínio do front.

**Opcional (mais rápido):** em vez do endereço público, use a rede interna da Railway no
`API_URL`, por exemplo `http://<nome-do-serviço-do-backend>.railway.internal:8080`.

## Teste rápido depois do deploy

- `https://<front>/` → tela de login.
- `https://<front>/api/certificados/verificar/TESTE` → JSON "não corresponde a nenhum
  certificado" (prova que o repasse para o backend funciona).
- `https://<front>/verificar.html?codigo=TESTE` → a mesma resposta, na página de verificação.
