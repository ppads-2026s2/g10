package br.edu.mackenzie.auditoriointeligente.material.dtos;

import br.edu.mackenzie.auditoriointeligente.material.entities.Material;

import java.time.Instant;

public record MaterialResponse(
        Long id,
        Long sessaoId,
        String titulo,
        String nomeArquivo,
        String tipoConteudo,
        long tamanhoBytes,
        String enviadoPor,
        Instant enviadoEm,
        String urlDownload
) {

    public static MaterialResponse de(Material m) {
        return new MaterialResponse(m.getId(), m.getSessao().getId(), m.getTitulo(), m.getNomeArquivo(),
                m.getTipoConteudo(), m.getTamanhoBytes(), m.getEnviadoPor().getNome(), m.getEnviadoEm(),
                "/api/materiais/" + m.getId() + "/arquivo");
    }
}
