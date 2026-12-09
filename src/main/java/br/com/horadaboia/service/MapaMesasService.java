package br.com.horadaboia.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import br.com.horadaboia.dto.MapaMesasResponse;
import br.com.horadaboia.dto.MapaMesasResponse.MesaNoMapa;
import br.com.horadaboia.dto.MapaMesasResponse.ReservaNoMapa;
import br.com.horadaboia.dto.MapaMesasResponse.SituacaoMesa;
import br.com.horadaboia.model.Mesa;
import br.com.horadaboia.model.Reserva;
import br.com.horadaboia.model.StatusReserva;
import br.com.horadaboia.repository.MesaRepository;
import br.com.horadaboia.repository.ReservaRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Mapa das mesas em um momento. Regra:
 * OCUPADA: há reserva COMPARECEU cobrindo o momento (cliente já sentou);
 * RESERVADA: há reserva CONFIRMADA cobrindo o momento (aguardando o cliente);
 * LIVRE: nenhuma das duas. Em qualquer caso informa a próxima reserva confirmada do dia.
 */
@Service
public class MapaMesasService {

    private final MesaRepository mesaRepository;
    private final ReservaRepository reservaRepository;
    private final Clock clock;

    public MapaMesasService(MesaRepository mesaRepository, ReservaRepository reservaRepository, Clock clock) {
        this.mesaRepository = mesaRepository;
        this.reservaRepository = reservaRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public MapaMesasResponse mapa(LocalDateTime momentoInformado) {
        LocalDateTime momento = momentoInformado != null ? momentoInformado : LocalDateTime.now(clock);
        LocalDateTime inicioDoDia = momento.toLocalDate().atStartOfDay();
        List<Reserva> reservasDoDia = reservaRepository.ativasNoPeriodo(inicioDoDia, inicioDoDia.plusDays(1));
        Map<Long, List<Reserva>> porMesa = reservasDoDia.stream()
                .collect(Collectors.groupingBy(r -> r.getMesa().getId()));

        List<Mesa> mesas = mesaRepository.findAllByOrderByIdentificacaoAsc().stream().filter(Mesa::isAtiva).toList();
        List<MesaNoMapa> linhas = mesas.stream().map(mesa -> montar(mesa, porMesa.getOrDefault(mesa.getId(), List.of()), momento)).toList();

        Map<SituacaoMesa, Long> contagem = linhas.stream().collect(Collectors.groupingBy(MesaNoMapa::situacao, Collectors.counting()));
        return new MapaMesasResponse(momento, linhas,
                contagem.getOrDefault(SituacaoMesa.LIVRE, 0L).intValue(),
                contagem.getOrDefault(SituacaoMesa.RESERVADA, 0L).intValue(),
                contagem.getOrDefault(SituacaoMesa.OCUPADA, 0L).intValue());
    }

    private MesaNoMapa montar(Mesa mesa, List<Reserva> reservas, LocalDateTime momento) {
        Reserva atual = reservas.stream().filter(r -> cobre(r, momento))
                .min((a, b) -> prioridade(a) - prioridade(b)).orElse(null);
        Reserva proxima = reservas.stream()
                .filter(r -> r.getStatus() == StatusReserva.CONFIRMADA && r.getInicio().isAfter(momento))
                .findFirst().orElse(null);
        SituacaoMesa situacao = atual == null ? SituacaoMesa.LIVRE
                : atual.getStatus() == StatusReserva.COMPARECEU ? SituacaoMesa.OCUPADA : SituacaoMesa.RESERVADA;
        return new MesaNoMapa(mesa.getId(), mesa.getIdentificacao(), mesa.getCapacidade(), situacao,
                atual == null ? null : resumo(atual), proxima == null ? null : resumo(proxima));
    }

    /** Cliente presente (COMPARECEU) tem prioridade sobre a confirmada. */
    private static int prioridade(Reserva r) {
        return r.getStatus() == StatusReserva.COMPARECEU ? 0 : 1;
    }

    private static boolean cobre(Reserva r, LocalDateTime momento) {
        return !r.getInicio().isAfter(momento) && r.getFim().isAfter(momento);
    }

    private static ReservaNoMapa resumo(Reserva r) {
        String nome = r.getUsuario() != null ? r.getUsuario().getNome() : r.getNomeConvidado();
        String telefone = r.getUsuario() != null ? r.getUsuario().getTelefone() : r.getTelefoneConvidado();
        return new ReservaNoMapa(r.getId(), r.getCodigo(), nome, telefone, r.getNumeroPessoas(), r.getInicio(), r.getFim(), r.getStatus());
    }
}
