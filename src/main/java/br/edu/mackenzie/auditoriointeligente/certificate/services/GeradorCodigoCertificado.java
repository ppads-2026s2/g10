package br.edu.mackenzie.auditoriointeligente.certificate.services;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;

/**
 * Código de verificação impresso no certificado, no formato "7K3Q-9M2X-HD4P".
 *
 * Curto para ser digitado, aleatório para não ser adivinhado (31^12 combinações) e sem caracteres
 * que se confundem no papel (0/O, 1/I/L). A unicidade é conferida no banco (CertificadoService).
 */
@Component
public class GeradorCodigoCertificado {

    static final String ALFABETO = "23456789ABCDEFGHJKMNPQRSTUVWXYZ";
    private static final int BLOCOS = 3;
    private static final int TAMANHO_BLOCO = 4;

    private final SecureRandom aleatorio = new SecureRandom();

    public String gerar() {
        StringBuilder codigo = new StringBuilder(BLOCOS * (TAMANHO_BLOCO + 1));
        for (int bloco = 0; bloco < BLOCOS; bloco++) {
            if (bloco > 0) {
                codigo.append('-');
            }
            for (int i = 0; i < TAMANHO_BLOCO; i++) {
                codigo.append(ALFABETO.charAt(aleatorio.nextInt(ALFABETO.length())));
            }
        }
        return codigo.toString();
    }

    /** Aceita o código digitado com minúsculas e espaços nas pontas. */
    public static String normalizar(String codigo) {
        return codigo == null ? "" : codigo.trim().toUpperCase();
    }
}
