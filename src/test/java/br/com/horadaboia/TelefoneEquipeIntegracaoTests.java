package br.com.horadaboia;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** O telefone digitado pela equipe (reserva de balcão e cadastro de atendente) é validado e padronizado. */
class TelefoneEquipeIntegracaoTests extends TesteIntegracaoBase {

    private ResultActions balcao(String token, String telefone) throws Exception {
        String corpo = json(Map.of("nome", "Cliente de Balcão", "telefone", telefone,
                "data", AMANHA.toString(), "hora", "19:00", "pessoas", 2));
        return mvc.perform(post("/api/atendimento/reservas").header("Authorization", bearer(token))
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    private ResultActions novoAtendente(String telefone) throws Exception {
        String corpo = json(Map.of("nome", "Atendente Novo", "email", "a-" + UUID.randomUUID() + "@teste.local",
                "telefone", telefone, "senha", "senha12345"));
        return mvc.perform(post("/api/atendentes").header("Authorization", bearer(tokenAdmin()))
                .contentType(MediaType.APPLICATION_JSON).content(corpo));
    }

    @Test
    @DisplayName("Reserva de balcão recusa telefone inválido e guarda o válido formatado")
    void balcao() throws Exception {
        criarMesa(4);
        String equipe = criarAtendenteEEntrar();
        for (String invalido : new String[] {"abc", "123", "83 9999", "(83) 89999-0000", "8399999000099999"}) {
            balcao(equipe, invalido).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.mensagem").value(containsString("Telefone inválido")));
        }
        balcao(equipe, "83988880000").andExpect(status().isCreated())
                .andExpect(jsonPath("$.clienteTelefone").value("(83) 98888-0000"));
    }

    @Test
    @DisplayName("Cadastro de atendente: telefone opcional, mas se informado precisa ser válido")
    void atendente() throws Exception {
        novoAtendente("abc").andExpect(status().isBadRequest());
        novoAtendente("83988880000").andExpect(status().isCreated()).andExpect(jsonPath("$.telefone").value("(83) 98888-0000"));
    }
}
