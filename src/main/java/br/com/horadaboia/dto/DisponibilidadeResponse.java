package br.com.horadaboia.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * Horários da grade do dia: {@code horarios} são os livres e {@code indisponiveis} os da mesma grade que não
 * podem ser reservados (mesas ocupadas ou antecedência mínima), para a tela mostrá-los desabilitados.
 */
public record DisponibilidadeResponse(LocalDate data, int pessoas, int duracaoMinutos, List<LocalTime> horarios,
                                      List<LocalTime> indisponiveis) {
}
