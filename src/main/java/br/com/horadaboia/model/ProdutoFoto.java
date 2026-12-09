package br.com.horadaboia.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Lob;
import jakarta.persistence.Table;

/** Foto enviada pelo administrador. Tabela separada para que listar produtos não carregue as imagens. */
@Entity
@Table(name = "produto_foto")
public class ProdutoFoto {

    @Id
    @Column(name = "produto_id")
    private Long produtoId;

    @Column(name = "tipo_conteudo", nullable = false, length = 30)
    private String tipoConteudo;

    @Lob
    @Column(nullable = false, columnDefinition = "MEDIUMBLOB")
    private byte[] conteudo;

    protected ProdutoFoto() {
    }

    public ProdutoFoto(Long produtoId, String tipoConteudo, byte[] conteudo) {
        this.produtoId = produtoId;
        this.tipoConteudo = tipoConteudo;
        this.conteudo = conteudo;
    }

    public Long getProdutoId() { return produtoId; }
    public String getTipoConteudo() { return tipoConteudo; }
    public void setTipoConteudo(String tipoConteudo) { this.tipoConteudo = tipoConteudo; }
    public byte[] getConteudo() { return conteudo; }
    public void setConteudo(byte[] conteudo) { this.conteudo = conteudo; }
}
