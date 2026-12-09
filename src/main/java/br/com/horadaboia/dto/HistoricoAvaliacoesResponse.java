package br.com.horadaboia.dto;

import java.util.List;

/** Resumo (média, total e quantidade por nota) mais a lista das avaliações, da mais recente para a mais antiga. */
public record HistoricoAvaliacoesResponse(Resumo resumo, List<AvaliacaoResponse> avaliacoes) {

    /** {@code porNota[0]} é a quantidade de 1 estrela e {@code porNota[4]}, a de 5 estrelas. */
    public record Resumo(double media, long total, long[] porNota) {
    }
}
