package br.com.horadaboia.dto;

import java.math.BigDecimal;

import br.com.horadaboia.model.CategoriaProduto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Dados de um prato ou bebida. Chegam como parte JSON ("dados") de uma requisição multipart, junto da foto. */
public record ProdutoRequest(
        @NotBlank(message = "Informe o nome do produto.") @Size(max = 100, message = "O nome deve ter até 100 caracteres.") String nome,
        @NotBlank(message = "Informe a descrição.") @Size(max = 400, message = "A descrição deve ter até 400 caracteres.") String descricao,
        @NotNull(message = "Informe o preço.")
        @DecimalMin(value = "0.01", message = "O preço deve ser maior que zero.")
        @DecimalMax(value = "99999.99", message = "O preço máximo é 99999,99.")
        @Digits(integer = 5, fraction = 2, message = "O preço deve ter no máximo 2 casas decimais.") BigDecimal preco,
        @NotNull(message = "Informe a categoria (PRATO, SOBREMESA ou BEBIDA).") CategoriaProduto categoria,
        Boolean ativo,
        /** Na edição: true volta para a foto padrão, descartando a foto enviada. */
        Boolean removerFoto) {
}
