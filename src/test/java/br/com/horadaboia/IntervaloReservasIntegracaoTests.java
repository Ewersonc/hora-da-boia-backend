package br.com.horadaboia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/**
 * Duração, intervalo de preparo e grade de horários: a disponibilidade mostrada e a validação da reserva
 * precisam concordar, e uma reserva só ocupa a própria mesa.
 *
 * Cenário padrão: funcionamento das 12:00 às 23:00, reserva de 90 min, 15 min de preparo e horários de 15 em 15.
 */
class IntervaloReservasIntegracaoTests extends TesteIntegracaoBase {

    @BeforeEach
    void configurarCenario() {
        jdbc.update("UPDATE configuracao_reserva SET duracao_minutos = 90, intervalo_preparo_minutos = 15, passo_minutos = 15 WHERE id = 1");
        jdbc.update("UPDATE horario_funcionamento SET abertura = '12:00:00', fechamento = '23:00:00'");
    }

    private List<String> horarios(String campo, int pessoas) throws Exception {
        String corpo = consultar(null, "/api/disponibilidade?data=" + AMANHA + "&pessoas=" + pessoas)
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        List<String> lista = new ArrayList<>();
        for (JsonNode no : mapper.readTree(corpo).get(campo)) {
            lista.add(no.asText().substring(0, 5));
        }
        return lista;
    }

    @Test
    @DisplayName("Reserva às 19:00 libera a mesa às 20:45 (90 min + 15 min de preparo) e bloqueia só o intervalo ao redor")
    void horariosAposUmaReserva() throws Exception {
        criarMesa(4);
        criarReserva(cadastrarCliente(), AMANHA, "19:00", 2).andExpect(status().isCreated());

        List<String> livres = horarios("horarios", 2);
        assertThat(livres).contains("17:15", "20:45", "21:00");
        assertThat(livres).doesNotContain("17:30", "18:00", "19:00", "20:00", "20:30");
        assertThat(horarios("indisponiveis", 2)).contains("17:30", "19:00", "20:30").doesNotContain("20:45");
    }

    @Test
    @DisplayName("Na mesma mesa: 20:30 é recusado por falta de preparo e 20:45 é aceito")
    void reservasProximasNaMesmaMesa() throws Exception {
        criarMesa(4);
        criarReserva(cadastrarCliente(), AMANHA, "19:00", 2).andExpect(status().isCreated());

        criarReserva(cadastrarCliente(), AMANHA, "20:30", 2).andExpect(status().isConflict());
        criarReserva(cadastrarCliente(), AMANHA, "18:00", 2).andExpect(status().isConflict());
        criarReserva(cadastrarCliente(), AMANHA, "20:45", 2).andExpect(status().isCreated());
        criarReserva(cadastrarCliente(), AMANHA, "17:15", 2).andExpect(status().isCreated());
    }

    @Test
    @DisplayName("Uma reserva não bloqueia as outras mesas")
    void outrasMesasContinuamLivres() throws Exception {
        criarMesa(4);
        criarMesa(4);

        criarReserva(cadastrarCliente(), AMANHA, "19:00", 2).andExpect(status().isCreated());
        assertThat(horarios("horarios", 2)).contains("19:00");
        criarReserva(cadastrarCliente(), AMANHA, "19:00", 2).andExpect(status().isCreated());
        assertThat(horarios("horarios", 2)).doesNotContain("19:00");
        criarReserva(cadastrarCliente(), AMANHA, "19:00", 2).andExpect(status().isConflict());
    }

    @Test
    @DisplayName("O que a disponibilidade oferece é exatamente o que a criação de reserva aceita")
    void disponibilidadeIgualAValidacao() throws Exception {
        criarMesa(4);
        criarReserva(cadastrarCliente(), AMANHA, "19:00", 2).andExpect(status().isCreated());
        List<String> livres = horarios("horarios", 2);
        List<String> todos = new ArrayList<>(livres);
        todos.addAll(horarios("indisponiveis", 2));
        assertThat(todos).isNotEmpty();

        String cliente = cadastrarCliente();
        for (String hora : todos) {
            var resultado = criarReserva(cliente, AMANHA, hora, 2);
            if (livres.contains(hora)) {
                resultado.andExpect(status().isCreated());
                jdbc.update("DELETE FROM reserva WHERE id = ?", idDaReserva(resultado));
            } else {
                resultado.andExpect(status().isConflict());
            }
        }
    }

    @Test
    @DisplayName("Reserva nunca ultrapassa o fechamento")
    void respeitaOFechamento() throws Exception {
        criarMesa(4);
        List<String> livres = horarios("horarios", 2);
        assertThat(livres).contains("21:30").doesNotContain("21:45", "22:00");
        criarReserva(cadastrarCliente(), AMANHA, "21:45", 2).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("A grade começa na abertura: com abertura 12:10 e passo de 30, 12:40 vale e 12:30 não")
    void gradeRelativaAAbertura() throws Exception {
        jdbc.update("UPDATE configuracao_reserva SET passo_minutos = 30 WHERE id = 1");
        jdbc.update("UPDATE horario_funcionamento SET abertura = '12:10:00'");
        criarMesa(4);

        List<String> livres = horarios("horarios", 2);
        assertThat(livres).contains("12:10", "12:40").doesNotContain("12:30");
        criarReserva(cadastrarCliente(), AMANHA, "12:40", 2).andExpect(status().isCreated());
        criarReserva(cadastrarCliente(), AMANHA, "12:30", 2).andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("30 minutos")));
    }

    @Test
    @DisplayName("Intervalo de preparo e passo são configuráveis e validados")
    void parametrosConfiguraveis() throws Exception {
        String admin = tokenAdmin();
        Map<String, Object> corpo = Map.of("duracaoMinutos", 60, "antecedenciaMinMinutos", 60, "antecedenciaMaxDias", 30,
                "prazoCancelamentoMinutos", 120, "toleranciaAtrasoMinutos", 15, "intervaloPreparoMinutos", 10, "passoMinutos", 20);
        mvc.perform(put("/api/configuracoes/reservas").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content(json(corpo))).andExpect(status().isOk())
                .andExpect(jsonPath("$.intervaloPreparoMinutos").value(10)).andExpect(jsonPath("$.passoMinutos").value(20));

        Map<String, Object> invalido = Map.of("duracaoMinutos", 60, "antecedenciaMinMinutos", 60, "antecedenciaMaxDias", 30,
                "prazoCancelamentoMinutos", 120, "toleranciaAtrasoMinutos", 15, "intervaloPreparoMinutos", -1, "passoMinutos", 3);
        mvc.perform(put("/api/configuracoes/reservas").header("Authorization", bearer(admin))
                .contentType(MediaType.APPLICATION_JSON).content(json(invalido))).andExpect(status().isBadRequest());
    }
}
