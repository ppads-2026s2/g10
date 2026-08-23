# Projeto: Auditório Inteligente

**Stakeholders:** FCI (Direção e Coordenação de Extensão)

**Finalidade:** Atender às demandas de automação de eventos da FCI, com o objetivo de criar mecanismos mais eficientes para a gestão dos eventos promovidos pela faculdade.

Dados os prazos, os stakeholders observaram a necessidade de um processo mais automatizado e robusto para a gestão dos eventos realizados pela faculdade.

**Causa raiz:** Os alunos recebem informações sobre os eventos por meio da coordenação, porém algumas acabam passando despercebidas, pois há muitas atividades simultâneas. Isso gera um esforço operacional muito grande, já que a maioria dos processos ainda é manual.

## Contexto

Eventos principais da FCI (WTT e STI), ofertados para 3.500 alunos, sendo eles:

- Graduação presencial
- EaD
- Lato sensu
- Stricto sensu
- Alunos de outros cursos (FAU, Engenharia e CCSA)

Existem vários outros eventos que a FCI oferece durante o ano letivo:

- Oficinas
- Grupos de estudo
- Palestras (nacionais e internacionais)
- Seminários
- Visitas técnicas
- Workshops
- Hackathons

Eventos fora do contexto desses dois grandes eventos:

- **AI Talks** — evento mensal promovido pela FCI, que debate o impacto, os desafios éticos, a infraestrutura e as aplicações práticas da Inteligência Artificial nos negócios e na sociedade.
- **IAM (Centro Mackenzie de Inteligência Artificial)** — promove e participa de eventos voltados à inovação, pesquisa aplicada e negócios.
- **Laboratório de pesquisa** — promove seminários e palestras com convidados internacionais.

Há necessidade de divulgar melhor essas atividades em uma plataforma digital.

Há também necessidade de controlar as participações, de modo a facilitar o registro de AC/APO, bem como a emissão de certificados de participação, o armazenamento de evidências dos eventos para controle dos stakeholders e a visualização de dashboards sobre os eventos.

### Pontos principais levantados

**Registro centralizado de eventos** — um lugar único onde seja possível cadastrar o que vai acontecer e quando.

**Mecanismos de inscrição com controle de vagas** — necessário porque:

- Eventos presenciais têm limite físico (ex.: sala com 60 lugares não pode abrir para 90 pessoas).
- Eventos digitais (via Teams, por exemplo) não têm limite de vagas e podem ser abertos livremente para todos em um horário determinado.

**Fluxo pós-evento** — depois que o aluno se inscreve e participa, o processo segue assim:

1. Registro de presença no evento;
2. Emissão de certificado;
3. Pontuação em atividades complementares.

**Objetivo final** — ter tudo isso organizado de forma sistemática, tanto para dar mais efetividade à gestão dos eventos quanto para que os próprios stakeholders (alunos) tenham mais consciência e aproveitamento de tudo o que está disponível para eles.

### Requisitos que o sistema deverá ter, a pedido dos stakeholders

![Requisitos do sistema](images/image1.png)

## Perspectiva do Produto

A solução deve ser entendida como um sistema de apoio à gestão do ciclo de eventos. A forma de implementação é deliberadamente aberta: a equipe poderá decidir como estruturar a aplicação e em quais plataformas irá disponibilizá-la, desde que os fluxos funcionais e as regras de negócio essenciais descritos neste documento sejam preservados.

### Exemplos de sistemas inteligentes

- Sistema de presença em atividades do Mackenzie
- TecHub (Google)
- Eventim

![Tela - Calendário de eventos por tema](images/image2.png)
*Legenda: Tela - Calendário de eventos por tema. Fonte: Site TecHub*

![Tela - Evento cadastrado com sucesso](images/image3.png)
*Legenda: Tela - Evento cadastrado com sucesso. Fonte: Site TecHub*

![Tela - Cancelar evento](images/image4.png)
*Legenda: Tela - Cancelar evento. Fonte: Site TecHub*

![Tela - Minhas Reservas](images/image5.png)
*Legenda: Tela - Minhas Reservas. Fonte: Site TecHub*

![Tela - Todas as Palestras Disponíveis](images/image6.png)
*Legenda: Tela - Todas as Palestras Disponíveis. Fonte: Fórum de Aprendizagem Transformadora Mackenzie*

![Tela - Eventos disponíveis](images/image7.png)
*Legenda: Tela - Eventos disponíveis. Fonte: Eventim*

![Tela - Sobre o evento](images/image8.png)
*Legenda: Tela - Sobre o evento. Fonte: Eventim*

![Tela - Comprar o evento](images/image9.png)
*Legenda: Tela - Comprar o evento. Fonte: Eventim*

![Tela - Localização exata do evento](images/image10.png)
*Legenda: Tela - Localização exata do evento. Fonte: Eventim*

> **Insight:** mapa da universidade mostrando o local exato do evento.

![Tela - Filtro de busca dos eventos](images/image11.png)
*Legenda: Tela - Filtro de busca dos eventos. Fonte: Eventim*
