package br.com.horadaboia.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import br.com.horadaboia.dto.AvaliacaoRequest;
import br.com.horadaboia.dto.AvaliacaoResponse;
import br.com.horadaboia.dto.HistoricoAvaliacoesResponse;
import br.com.horadaboia.dto.HistoricoAvaliacoesResponse.Resumo;
import br.com.horadaboia.exception.RecursoNaoEncontradoException;
import br.com.horadaboia.exception.RegraNegocioException;
import br.com.horadaboia.model.Avaliacao;
import br.com.horadaboia.model.Reserva;
import br.com.horadaboia.model.StatusReserva;
import br.com.horadaboia.model.Usuario;
import br.com.horadaboia.repository.AvaliacaoRepository;
import br.com.horadaboia.repository.ReservaRepository;
import br.com.horadaboia.repository.UsuarioRepository;
import br.com.horadaboia.security.UsuarioAutenticado;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Avaliações dos clientes. Só o dono da reserva avalia, uma vez por reserva, e só depois da visita:
 * reserva marcada como COMPARECEU, ou confirmada cujo horário já terminou.
 */
@Service
public class AvaliacaoService {

    private final AvaliacaoRepository avaliacaoRepository;
    private final ReservaRepository reservaRepository;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    public AvaliacaoService(AvaliacaoRepository avaliacaoRepository, ReservaRepository reservaRepository,
                            UsuarioRepository usuarioRepository, Clock clock) {
        this.avaliacaoRepository = avaliacaoRepository;
        this.reservaRepository = reservaRepository;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Transactional
    public AvaliacaoResponse avaliar(UsuarioAutenticado autor, AvaliacaoRequest r) {
        Reserva reserva = reservaRepository.findById(r.reservaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Reserva não encontrada."));
        // Reserva de outro cliente (ou de balcão) responde como inexistente, sem revelar que existe.
        if (reserva.getUsuario() == null || !reserva.getUsuario().getId().equals(autor.id())) {
            throw new RecursoNaoEncontradoException("Reserva não encontrada.");
        }
        boolean visitaFeita = reserva.getStatus() == StatusReserva.COMPARECEU
                || (reserva.getStatus() == StatusReserva.CONFIRMADA && !reserva.getFim().isAfter(LocalDateTime.now(clock)));
        if (!visitaFeita) {
            throw new RegraNegocioException("Você só pode avaliar depois da visita.");
        }
        if (avaliacaoRepository.existsByReservaId(reserva.getId())) {
            throw new RegraNegocioException("Esta reserva já foi avaliada.");
        }
        Usuario cliente = usuarioRepository.findById(autor.id())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário não encontrado."));

        Avaliacao avaliacao = new Avaliacao();
        avaliacao.setReserva(reserva);
        avaliacao.setCliente(cliente);
        avaliacao.setNota(r.nota());
        String comentario = r.comentario() == null ? "" : r.comentario().trim();
        avaliacao.setComentario(comentario.isEmpty() ? null : comentario);
        avaliacao.setCriadoEm(LocalDateTime.now(clock));
        try {
            return AvaliacaoResponse.de(avaliacaoRepository.saveAndFlush(avaliacao));
        } catch (DataIntegrityViolationException ex) {
            // duas avaliações simultâneas da mesma reserva: a restrição única do banco barra a segunda
            throw new RegraNegocioException("Esta reserva já foi avaliada.");
        }
    }

    @Transactional(readOnly = true)
    public List<AvaliacaoResponse> minhas(UsuarioAutenticado autor) {
        return avaliacaoRepository.doCliente(autor.id()).stream()
                .map(a -> new AvaliacaoResponse(a.getId(), a.getReserva().getId(), a.getNota(), a.getComentario(),
                        a.getCriadoEm(), null, a.getReserva().getInicio()))
                .toList();
    }

    @Transactional(readOnly = true)
    public HistoricoAvaliacoesResponse historico(Integer nota) {
        long[] porNota = new long[5];
        for (Object[] linha : avaliacaoRepository.contagemPorNota()) {
            porNota[((Number) linha[0]).intValue() - 1] = ((Number) linha[1]).longValue();
        }
        long total = 0;
        long soma = 0;
        for (int i = 0; i < 5; i++) {
            total += porNota[i];
            soma += porNota[i] * (i + 1);
        }
        double media = total == 0 ? 0 : Math.round(soma * 10.0 / total) / 10.0;
        List<AvaliacaoResponse> lista = avaliacaoRepository.historico(nota).stream().map(AvaliacaoResponse::de).toList();
        return new HistoricoAvaliacoesResponse(new Resumo(media, total, porNota), lista);
    }
}
