package br.com.horadaboia.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record AvaliacaoRequest(
        @NotNull(message = "Informe a reserva.") Long reservaId,
        @Min(value = 1, message = "A nota deve ser de 1 a 5 estrelas.") @Max(value = 5, message = "A nota deve ser de 1 a 5 estrelas.") int nota,
        @Size(max = 300, message = "O comentário deve ter até 300 caracteres.") String comentario) {
}
