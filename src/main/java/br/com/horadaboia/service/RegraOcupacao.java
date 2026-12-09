package br.com.horadaboia.service;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.ChronoUnit;

/**
 * Regra única de ocupação de mesa. A consulta de horários livres e a criação/alteração de reservas usam
 * estas mesmas funções, para que o que o cliente vê como livre seja exatamente o que o backend aceita.
 *
 * Uma reserva ocupa a mesa de início a fim. Além disso, a mesa precisa de um intervalo de preparo
 * (folga) livre antes e depois de cada reserva, para limpeza e arrumação.
 */
final class RegraOcupacao {

    private RegraOcupacao() {
    }

    /** Início da janela que precisa estar livre na mesa para receber uma reserva que começa em {@code inicio}. */
    static LocalDateTime inicioDaJanela(LocalDateTime inicio, int folgaMinutos) {
        return inicio.minusMinutes(folgaMinutos);
    }

    /** Fim da janela que precisa estar livre na mesa para receber uma reserva que termina em {@code fim}. */
    static LocalDateTime fimDaJanela(LocalDateTime fim, int folgaMinutos) {
        return fim.plusMinutes(folgaMinutos);
    }

    /** True se a reserva existente impede a nova na mesma mesa, considerando a folga de preparo. */
    static boolean conflita(LocalDateTime inicioNovo, LocalDateTime fimNovo,
                            LocalDateTime inicioExistente, LocalDateTime fimExistente, int folgaMinutos) {
        return inicioExistente.isBefore(fimDaJanela(fimNovo, folgaMinutos))
                && fimExistente.isAfter(inicioDaJanela(inicioNovo, folgaMinutos));
    }

    /** O horário precisa cair na grade que começa na abertura e avança de {@code passoMinutos} em {@code passoMinutos}. */
    static boolean alinhadoNaGrade(LocalTime abertura, LocalTime inicio, int passoMinutos) {
        long minutos = ChronoUnit.MINUTES.between(abertura, inicio);
        return Math.floorMod(minutos, (long) passoMinutos) == 0;
    }
}
