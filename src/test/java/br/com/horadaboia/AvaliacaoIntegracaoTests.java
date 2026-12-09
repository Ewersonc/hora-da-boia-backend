package br.com.horadaboia;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.ZonedDateTime;
import java.util.HashMap;
import java.util.Map;

import br.com.horadaboia.config.TempoConfig;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Avaliação do cliente (1 a 5 estrelas, comentário curto) e histórico do administrador. */
class AvaliacaoIntegracaoTests extends TesteIntegracaoBase {

    private ResultActions avaliar(String token, long reservaId, int nota, String comentario) throws Exception {
        Map<String, Object> corpo = new HashMap<>();
        corpo.put("reservaId", reservaId);
        corpo.put("nota", nota);
        corpo.put("comentario", comentario);
        return mvc.perform(post("/api/avaliacoes").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(json(corpo)));
    }

    /** Cria uma reserva de amanhã às 19:00 e leva o relógio para depois do fim dela. */
    private long reservaJaRealizada(String token) throws Exception {
        criarMesa(4);
        long id = idDaReserva(criarReserva(token, AMANHA, "19:00", 2).andExpect(status().isCreated()));
        relogio.definir(ZonedDateTime.of(2026, 11, 17, 22, 0, 0, 0, TempoConfig.FUSO).toInstant());
        return id;
    }

    @Test
    @DisplayName("Não avalia antes da visita")
    void antesDaVisita() throws Exception {
        criarMesa(4);
        String cliente = cadastrarCliente();
        long id = idDaReserva(criarReserva(cliente, AMANHA, "19:00", 2).andExpect(status().isCreated()));
        avaliar(cliente, id, 5, "ótimo").andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value(containsString("depois da visita")));
    }

    @Test
    @DisplayName("Avalia uma vez; a segunda tentativa é recusada e a nota precisa ficar entre 1 e 5")
    void avaliaUmaVez() throws Exception {
        String cliente = cadastrarCliente();
        long id = reservaJaRealizada(cliente);

        avaliar(cliente, id, 0, null).andExpect(status().isBadRequest());
        avaliar(cliente, id, 6, null).andExpect(status().isBadRequest());
        avaliar(cliente, id, 5, "  Atendimento excelente!  ").andExpect(status().isCreated())
                .andExpect(jsonPath("$.nota").value(5)).andExpect(jsonPath("$.comentario").value("Atendimento excelente!"));
        avaliar(cliente, id, 4, null).andExpect(status().isConflict());
        consultar(cliente, "/api/avaliacoes/minhas").andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].reservaId").value(id));
    }

    @Test
    @DisplayName("Comentário vazio é aceito e comentário longo demais é recusado")
    void comentario() throws Exception {
        String cliente = cadastrarCliente();
        long id = reservaJaRealizada(cliente);
        avaliar(cliente, id, 4, "x".repeat(301)).andExpect(status().isBadRequest());
        avaliar(cliente, id, 4, "   ").andExpect(status().isCreated()).andExpect(jsonPath("$.comentario").doesNotExist());
    }

    @Test
    @DisplayName("Cliente não avalia a reserva de outra pessoa")
    void reservaDeOutro() throws Exception {
        long id = reservaJaRealizada(cadastrarCliente());
        avaliar(cadastrarCliente(), id, 5, "oi").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Administrador vê o histórico, o resumo e filtra por nota; os demais perfis não")
    void historicoDoAdministrador() throws Exception {
        String cliente = cadastrarCliente();
        long id = reservaJaRealizada(cliente);
        avaliar(cliente, id, 4, "Muito bom").andExpect(status().isCreated());

        String admin = tokenAdmin();
        consultar(admin, "/api/admin/avaliacoes").andExpect(status().isOk())
                .andExpect(jsonPath("$.resumo.total").value(1)).andExpect(jsonPath("$.resumo.media").value(4.0))
                .andExpect(jsonPath("$.resumo.porNota[3]").value(1))
                .andExpect(jsonPath("$.avaliacoes[0].clienteNome").value("Cliente Teste"));
        consultar(admin, "/api/admin/avaliacoes?nota=5").andExpect(jsonPath("$.avaliacoes.length()").value(0));
        consultar(admin, "/api/admin/avaliacoes?nota=4").andExpect(jsonPath("$.avaliacoes.length()").value(1));

        consultar(cliente, "/api/admin/avaliacoes").andExpect(status().isForbidden());
        consultar(criarAtendenteEEntrar(), "/api/admin/avaliacoes").andExpect(status().isForbidden());
    }
}
