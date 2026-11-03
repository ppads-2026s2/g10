# Diagrama de Classes (design) — Sprint 3

Diferente do `modelo-dominio.md` (conceitos do negócio, sem operações), este é o **diagrama de classes de software**: as classes Java que existem no backend, com os atributos e as operações principais. Mostra só o que a Sprint 3 acrescentou ou mudou; as classes de cadastro da Sprint 2 (Campus, Prédio, Espaço) aparecem apenas onde se relacionam com as novas.

## 1. Entidades (pacote `model`)

```mermaid
classDiagram
    direction LR

    class Usuario {
      -Long id
      -String nome
      -String email
      -String senhaHash
      -String microsoftId
      -PapelUsuario papel
      -Instant criadoEm
      +temSenha() boolean
      +normalizarEmail(String)$ String
    }

    class PapelUsuario {
      <<enumeration>>
      ORGANIZADOR
      ASSISTENTE
      PARTICIPANTE
    }

    class Evento {
      -Long id
      -String titulo
      -LocalDate dataInicio
      -LocalDate dataFim
      -StatusEvento status
      -String motivoCancelamento
      +aceitaInscricoes(LocalDate hoje) boolean
      +isCancelado() boolean
      +cancelar(String motivo, Instant agora)
    }

    class Sessao {
      -Long id
      -String titulo
      -TipoSessao tipo
      -LocalDate dataInicio
      -LocalTime horaInicio
      -LocalDate dataFim
      -LocalTime horaFim
      -Integer vagas
      +jaComecou(LocalDateTime agora) boolean
      +jaTerminou(LocalDateTime agora) boolean
      +estaEmAndamento(LocalDateTime agora) boolean
      +sobrepoeCom(Sessao outra) boolean
    }

    class Espaco {
      -Long id
      -String nome
      -TipoEspaco tipo
      +participaDeChecagemDeConflito() boolean
    }

    class Inscricao {
      -Long id
      -StatusInscricao status
      -boolean extra
      -String nomeExterno
      -String emailExterno
      -Instant criadaEm
      -Instant confirmadaEm
      -Instant canceladaEm
      +confirmada(Sessao, Usuario, Instant)$ Inscricao
      +naFilaDeEspera(Sessao, Usuario, Instant)$ Inscricao
      +extraDeUsuario(Sessao, Usuario, Usuario, Instant)$ Inscricao
      +extraSemConta(Sessao, String, String, Usuario, Instant)$ Inscricao
      +confirmar(Instant)
      +confirmarComoExtra(Usuario, Instant)
      +cancelar(Instant)
      +isAtiva() boolean
      +pertenceA(Long usuarioId) boolean
    }

    class StatusInscricao {
      <<enumeration>>
      CONFIRMADA
      EM_ESPERA
      CANCELADA
    }

    class Notificacao {
      -Long id
      -String titulo
      -String mensagem
      -boolean lida
      -Instant criadaEm
      +marcarComoLida()
    }

    Usuario --> PapelUsuario
    Evento "1" *-- "0..*" Sessao : possui
    Sessao "0..*" --> "0..1" Espaco : ocorre em
    Sessao "1" o-- "0..*" Inscricao : recebe
    Inscricao "0..*" --> "0..1" Usuario : participante
    Inscricao "0..*" --> "0..1" Usuario : registradaPor (assistente)
    Inscricao --> StatusInscricao
    Notificacao "0..*" --> "1" Usuario : destinatario
```

**Ciclo de vida da Inscrição:**

```mermaid
stateDiagram-v2
    [*] --> CONFIRMADA : inscrever (há vaga)
    [*] --> EM_ESPERA : inscrever (lotada)
    EM_ESPERA --> CONFIRMADA : promoverFila() — abriu vaga
    EM_ESPERA --> CONFIRMADA : registrarExtra() — chegou na porta e sobrou vaga
    CONFIRMADA --> CANCELADA : cancelar
    EM_ESPERA --> CANCELADA : cancelar
    CANCELADA --> [*]
```

## 2. Serviços e segurança (pacotes `service` e `security`)

```mermaid
classDiagram
    direction LR

    class InscricaoService {
      +inscrever(Long sessaoId, Long usuarioId) Inscricao
      +cancelarPeloParticipante(Long inscricaoId, Long usuarioId)
      +cancelarPelaOrganizacao(Long inscricaoId)
      +cancelarTodasDoEvento(Evento, String motivo) int
      +registrarExtra(Long sessaoId, String email, String nome, Long assistenteId) Inscricao
      +promoverFila(Sessao) List~Inscricao~
      +posicaoNaFila(Inscricao) Integer
      +ocupacaoPorSessao(Collection~Long~) Map~Long, OcupacaoSessao~
      -travarSessao(Long sessaoId) Sessao
    }

    class SessaoService {
      +criar(Sessao) Sessao
      +atualizar(Long id, Sessao dados) Sessao
      +excluir(Long id)
    }

    class EventoService {
      +excluirOuCancelar(Long id, String motivo)
      +calcularStatusExibicao(Evento, LocalDate) String
    }

    class CatalogoService {
      +buscarSessoes(Filtro, Long usuarioId) List~CatalogoSessaoResponse~
      +listarEventos() List~CatalogoEventoResponse~
    }

    class PainelInscricoesService {
      +minhasInscricoes(Long usuarioId) List~MinhaInscricaoResponse~
      +dashboard() List~DashboardEventoResponse~
      +inscritosDaSessao(Long, StatusInscricao) List~InscricaoGestaoResponse~
      +sessoesDoDia() List~AssistenteSessaoResponse~
    }

    class NotificacaoService {
      +notificar(Usuario, String titulo, String mensagem)
      +enviarSomenteEmail(String email, String nome, String titulo, String mensagem)
    }

    class EmailService {
      +enviar(EmailSolicitado)
      +habilitado() boolean
    }

    class UsuarioService {
      +cadastrarParticipante(String nome, String email, String senha) Usuario
      +autenticar(String email, String senha) Usuario
      +entrarComMicrosoft(String microsoftId, String email, String nome) Usuario
      +alterarPapel(Long id, PapelUsuario papel, Long organizadorId) Usuario
      +trocarSenha(Long id, String atual, String nova)
    }

    class TokenService {
      +gerar(Usuario) String
    }

    class SecurityConfig {
      +apiFilterChain() SecurityFilterChain
      +webFilterChain() SecurityFilterChain
    }

    class LoginMicrosoftSucessoHandler {
      +onAuthenticationSuccess()
    }

    SessaoService --> InscricaoService : vagas / fila
    EventoService --> InscricaoService : cancela inscrições
    CatalogoService --> InscricaoService : ocupação
    PainelInscricoesService --> InscricaoService
    PainelInscricoesService --> EventoService
    InscricaoService --> NotificacaoService : avisa promovidos
    NotificacaoService ..> EmailService : evento após o commit
    LoginMicrosoftSucessoHandler --> UsuarioService
    LoginMicrosoftSucessoHandler --> TokenService
    SecurityConfig ..> LoginMicrosoftSucessoHandler
```

## 3. Decisões de design

- **Uma única regra de ocupação, um único lugar.** Tudo que mexe na ocupação de uma sessão (inscrever, cancelar, promover a fila, registrar extra, mudar vagas, cancelar evento) passa pelo `InscricaoService` e trava a linha da sessão no banco (`SELECT ... FOR UPDATE`) antes de contar as vagas.
- **Fila de espera sem tabela própria.** É a `Inscricao` com status `EM_ESPERA`, ordenada por `criadaEm` (e `id` como desempate).
- **Duplicidade barrada em duas camadas**, como o conflito de horário da Sprint 2: na service (mensagem amigável) e por índice único parcial no banco (`uk_inscricao_ativa_usuario`).
- **E-mail depois do commit.** `NotificacaoService` publica um evento; `EnvioDeEmailListener` só envia depois que a transação foi gravada, em segundo plano. Se algo der errado e a operação for desfeita, ninguém recebe e-mail de algo que não aconteceu.
- **Login com senha e com Microsoft geram o mesmo token.** Depois de entrar, o resto do sistema não sabe (nem precisa saber) como a pessoa se autenticou.
- **Relógio injetável (`Clock`).** As regras de "a sessão já começou?" usam um `Clock`, para os testes simularem antes e depois do início.
