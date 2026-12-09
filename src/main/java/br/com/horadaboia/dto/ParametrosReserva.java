package br.com.horadaboia.dto;

import br.com.horadaboia.model.ConfiguracaoReserva;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

/**
 * Parâmetros das regras de reserva, usados na leitura e na atualização (RF07).
 * intervaloPreparoMinutos e passoMinutos são opcionais na atualização: quando ausentes, mantêm o valor atual.
 */
public record ParametrosReserva(
        @Min(value = 1, message = "A duração deve ser maior que zero.") int duracaoMinutos,
        @Min(value = 0, message = "A antecedência mínima não pode ser negativa.") int antecedenciaMinMinutos,
        @Min(value = 1, message = "A antecedência máxima deve ser de pelo menos 1 dia.") int antecedenciaMaxDias,
        @Min(value = 0, message = "O prazo de cancelamento não pode ser negativo.") int prazoCancelamentoMinutos,
        @Min(value = 0, message = "A tolerância de atraso não pode ser negativa.") int toleranciaAtrasoMinutos,
        @Min(value = 0, message = "O intervalo de preparo não pode ser negativo.")
        @Max(value = 240, message = "O intervalo de preparo deve ser de no máximo 240 minutos.") Integer intervaloPreparoMinutos,
        @Min(value = 5, message = "O passo entre horários deve ser de pelo menos 5 minutos.")
        @Max(value = 120, message = "O passo entre horários deve ser de no máximo 120 minutos.") Integer passoMinutos) {

    public static ParametrosReserva de(ConfiguracaoReserva c) {
        return new ParametrosReserva(c.getDuracaoMinutos(), c.getAntecedenciaMinMinutos(), c.getAntecedenciaMaxDias(),
                c.getPrazoCancelamentoMinutos(), c.getToleranciaAtrasoMinutos(),
                c.getIntervaloPreparoMinutos(), c.getPassoMinutos());
    }
}
