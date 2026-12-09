package br.com.horadaboia.dto;

import java.math.BigDecimal;
import java.time.ZoneOffset;

import br.com.horadaboia.model.CategoriaProduto;
import br.com.horadaboia.model.Produto;

/** fotoUrl é um caminho relativo à API; o frontend o completa com o endereço do backend. */
public record ProdutoResponse(Long id, String nome, String descricao, BigDecimal preco,
                              CategoriaProduto categoria, String fotoUrl, boolean ativo) {

    public static ProdutoResponse de(Produto p) {
        return new ProdutoResponse(p.getId(), p.getNome(), p.getDescricao(), p.getPreco(), p.getCategoria(),
                fotoUrl(p), p.isAtivo());
    }

    private static String fotoUrl(Produto p) {
        if (p.isFotoEnviada()) {
            // O parâmetro v muda a cada edição e evita que o navegador mostre a foto antiga.
            return "/api/produtos/" + p.getId() + "/foto?v=" + p.getAtualizadoEm().toEpochSecond(ZoneOffset.UTC);
        }
        if (p.getFotoPadrao() != null) {
            return FotosPadrao.resolver(p.getFotoPadrao());
        }
        return switch (p.getCategoria()) {
            case PRATO -> "/imagens/padrao-prato.svg";
            case SOBREMESA -> "/imagens/padrao-sobremesa.svg";
            case BEBIDA -> "/imagens/padrao-bebida.svg";
        };
    }
}
