package br.com.horadaboia.dto;

import java.time.LocalDateTime;
import java.util.List;

import br.com.horadaboia.model.StatusReserva;

/** Situação de cada mesa ativa em um momento: livre, reservada (confirmada, aguardando) ou ocupada (cliente presente). */
public record MapaMesasResponse(LocalDateTime momento, List<MesaNoMapa> mesas, int livres, int reservadas, int ocupadas) {

    public enum SituacaoMesa { LIVRE, RESERVADA, OCUPADA }

    public record ReservaNoMapa(Long id, String codigo, String clienteNome, String clienteTelefone, int numeroPessoas,
                                LocalDateTime inicio, LocalDateTime fim, StatusReserva status) {
    }

    /** {@code atual} é a reserva que cobre o momento; {@code proxima} é a próxima confirmada do dia nessa mesa. */
    public record MesaNoMapa(Long id, String identificacao, int capacidade, SituacaoMesa situacao,
                             ReservaNoMapa atual, ReservaNoMapa proxima) {
    }
}
