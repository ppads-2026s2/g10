package br.edu.mackenzie.auditoriointeligente.user.entities.enums;

/**
 * Papel de quem usa o sistema. Vai dentro do token de login e define o que cada um pode acessar:
 * <ul>
 *   <li>ORGANIZADOR: cadastros, gestão das inscrições, dashboard e usuários;</li>
 *   <li>ASSISTENTE: registra participantes "extras" na porta do evento (pelo celular);</li>
 *   <li>PARTICIPANTE: catálogo, inscrição/cancelamento e "Minhas inscrições".</li>
 * </ul>
 * Todos os papéis também podem se inscrever em sessões.
 */
public enum PapelUsuario {
    ORGANIZADOR,
    ASSISTENTE,
    PARTICIPANTE
}
