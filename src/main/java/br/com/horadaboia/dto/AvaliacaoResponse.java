package br.com.horadaboia.dto;

import java.time.LocalDateTime;

import br.com.horadaboia.model.Avaliacao;

public record AvaliacaoResponse(Long id, Long reservaId, int nota, String comentario, LocalDateTime criadoEm,
                                String clienteNome, LocalDateTime reservaInicio) {

    public static AvaliacaoResponse de(Avaliacao a) {
        return new AvaliacaoResponse(a.getId(), a.getReserva().getId(), a.getNota(), a.getComentario(), a.getCriadoEm(),
                a.getCliente().getNome(), a.getReserva().getInicio());
    }
}
