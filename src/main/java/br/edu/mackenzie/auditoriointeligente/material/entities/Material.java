package br.edu.mackenzie.auditoriointeligente.material.entities;

import br.edu.mackenzie.auditoriointeligente.event.entities.Sessao;
import br.edu.mackenzie.auditoriointeligente.user.entities.Usuario;
import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;

/**
 * Material compartilhado em uma sessão (slides, apostila...). Só os dados do arquivo: o
 * conteúdo fica em {@link MaterialConteudo}, para a listagem não carregar os bytes.
 */
@Entity
@Table(name = "material")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Material {

// Attributes

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "sessao_id", nullable = false)
    private Sessao sessao;

    @Column(nullable = false, length = 200)
    private String titulo;

    @Column(name = "nome_arquivo", nullable = false, length = 255)
    private String nomeArquivo;

    @Column(name = "tipo_conteudo", nullable = false, length = 150)
    private String tipoConteudo;

    @Column(name = "tamanho_bytes", nullable = false)
    private Long tamanhoBytes;

    @ManyToOne(optional = false)
    @JoinColumn(name = "enviado_por_id", nullable = false)
    private Usuario enviadoPor;

    @Column(name = "enviado_em", nullable = false)
    private Instant enviadoEm;

// Constructor

    public Material(Sessao sessao, String titulo, String nomeArquivo, String tipoConteudo, long tamanhoBytes,
                    Usuario enviadoPor, Instant enviadoEm) {
        this.sessao = sessao;
        this.titulo = titulo;
        this.nomeArquivo = nomeArquivo;
        this.tipoConteudo = tipoConteudo;
        this.tamanhoBytes = tamanhoBytes;
        this.enviadoPor = enviadoPor;
        this.enviadoEm = enviadoEm;
    }
}
