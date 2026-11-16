package br.edu.mackenzie.auditoriointeligente.event.entities.enums;

/**
 * Estado ADMINISTRATIVO do espaço, controlado pelo admin.
 *
 * O terceiro estado pedido pelo grupo ("Ocupado") NÃO existe aqui de propósito:
 * ele é calculado em tempo real (ver EspacoService#calcularStatusExibicao),
 * verificando se existe uma Sessão cujo período contém o instante atual.
 * Não faz sentido persistir isso, porque mudaria sozinho a cada minuto sem
 * nenhuma ação do usuário.
 */
public enum StatusEspaco {
    ATIVO,
    INATIVO
}
