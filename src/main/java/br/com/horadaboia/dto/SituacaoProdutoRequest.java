package br.com.horadaboia.dto;

import jakarta.validation.constraints.NotNull;

public record SituacaoProdutoRequest(@NotNull(message = "Informe a situação do produto.") Boolean ativo) {
}
