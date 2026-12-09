package br.com.horadaboia;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Mapa das mesas: livre, reservada (confirmada) e ocupada (cliente presente). */
class MapaMesasIntegracaoTests extends TesteIntegracaoBase {

    private String mapaEm(String hora) {
        return "/api/atendimento/mapa-mesas?momento=" + AMANHA + "T" + hora + ":00";
    }

    private String situacao(long mesaId) {
        return "$.mesas[?(@.id==" + mesaId + ")].situacao";
    }

    @Test
    @DisplayName("Mesa livre, reservada e ocupada conforme a reserva e o horário consultado")
    void situacoes() throws Exception {
        long mesa = criarMesa(4);
        String equipe = criarAtendenteEEntrar();
        consultar(equipe, mapaEm("19:00")).andExpect(status().isOk()).andExpect(jsonPath(situacao(mesa)).value("LIVRE"));

        long reserva = idDaReserva(criarReserva(cadastrarCliente(), AMANHA, "19:00", 2).andExpect(status().isCreated()));

        consultar(equipe, mapaEm("19:30")).andExpect(jsonPath(situacao(mesa)).value("RESERVADA"))
                .andExpect(jsonPath("$.reservadas").value(1)).andExpect(jsonPath("$.livres").value(0));
        consultar(equipe, mapaEm("18:00")).andExpect(jsonPath(situacao(mesa)).value("LIVRE"))
                .andExpect(jsonPath("$.mesas[0].proxima.codigo").isNotEmpty());

        mudarStatus(equipe, reserva, "COMPARECEU").andExpect(status().isOk());
        consultar(equipe, mapaEm("19:30")).andExpect(jsonPath(situacao(mesa)).value("OCUPADA"))
                .andExpect(jsonPath("$.ocupadas").value(1));
        // a reserva de 19:00 dura 120 min no cenário padrão dos testes: às 21:30 a mesa já está livre
        consultar(equipe, mapaEm("21:30")).andExpect(jsonPath(situacao(mesa)).value("LIVRE"));
    }

    @Test
    @DisplayName("Mesa desativada não aparece no mapa")
    void mesaDesativada() throws Exception {
        long mesa = criarMesa(4);
        jdbc.update("UPDATE mesa SET ativa = FALSE WHERE id = ?", mesa);
        consultar(criarAtendenteEEntrar(), mapaEm("19:00")).andExpect(jsonPath(situacao(mesa)).isEmpty());
    }

    @Test
    @DisplayName("Mapa exige equipe: cliente recebe 403 e sem login, 401")
    void permissao() throws Exception {
        consultar(null, mapaEm("19:00")).andExpect(status().isUnauthorized());
        consultar(cadastrarCliente(), mapaEm("19:00")).andExpect(status().isForbidden());
    }
}
