package br.com.horadaboia.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IdentificacaoRequest(
        @NotBlank(message = "Informe o nome.") @Size(min = 2, max = 100, message = "O nome deve ter de 2 a 100 caracteres.") String nome,
        @NotBlank(message = "Informe o telefone.") @Size(max = 30, message = "Telefone inválido.") String telefone) {
}
