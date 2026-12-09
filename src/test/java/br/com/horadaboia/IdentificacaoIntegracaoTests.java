package br.com.horadaboia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.ResultActions;

/** Identificação do cliente por nome e telefone (botão "Agendar horário"). */
class IdentificacaoIntegracaoTests extends TesteIntegracaoBase {

    /** Celular válido e aleatório: DDD 83, nono dígito 9 e mais 8 dígitos. */
    private String telefoneNovo() {
        return "839" + String.format("%08d", ThreadLocalRandom.current().nextInt(100_000_000));
    }

    private ResultActions identificar(String nome, String telefone) throws Exception {
        return mvc.perform(post("/api/auth/identificacao").contentType(MediaType.APPLICATION_JSON)
                .content(json(Map.of("nome", nome, "telefone", telefone))));
    }

    private long idDe(ResultActions resultado) throws Exception {
        return mapper.readTree(resultado.andReturn().getResponse().getContentAsString()).get("usuarioId").asLong();
    }

    @Test
    @DisplayName("Telefone novo cadastra o cliente sem e-mail e sem senha")
    void cadastraClienteNovo() throws Exception {
        String telefone = telefoneNovo();
        identificar("Maria Souza", telefone)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("CLIENTE"))
                .andExpect(jsonPath("$.nome").value("Maria Souza"))
                .andExpect(jsonPath("$.token").isNotEmpty());

        Map<String, Object> linha = jdbc.queryForMap(
                "SELECT email, senha_hash, telefone_normalizado FROM usuario WHERE telefone_normalizado = ?", telefone);
        assertThat(linha.get("email")).isNull();
        assertThat(linha.get("senha_hash")).isNull();
    }

    @Test
    @DisplayName("Mesmo telefone, em outro formato, reaproveita o cadastro e não duplica")
    void reaproveitaCadastro() throws Exception {
        String telefone = telefoneNovo();
        long primeiro = idDe(identificar("Maria Souza", telefone));
        String formatado = "(" + telefone.substring(0, 2) + ") " + telefone.substring(2, 7) + "-" + telefone.substring(7);
        ResultActions segundo = identificar("Outro Nome", formatado);
        segundo.andExpect(status().isOk()).andExpect(jsonPath("$.nome").value("Maria Souza"));
        long idSegundo = idDe(segundo);
        long idTerceiro = idDe(identificar("Maria", "+55 " + formatado));

        assertThat(idSegundo).isEqualTo(primeiro);
        assertThat(idTerceiro).isEqualTo(primeiro);
        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM usuario WHERE telefone_normalizado = ?", Integer.class, telefone);
        assertThat(total).isEqualTo(1);
    }

    @Test
    @DisplayName("Telefone ou nome inválidos retornam 400")
    void validacoes() throws Exception {
        identificar("Maria Souza", "123").andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value(containsString("Telefone inválido")));
        identificar("Maria Souza", "83099990000").andExpect(status().isBadRequest());
        identificar("Maria Souza", "8333330000x1").andExpect(status().isBadRequest());
        identificar(" ", telefoneNovo()).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("Telefone de conta com e-mail e senha não entra só pelo telefone")
    void contaComSenhaExigeLogin() throws Exception {
        cadastrarCliente(); // usa o telefone 83999990000
        identificar("Qualquer Pessoa", "83999990000").andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value(containsString("e-mail e senha")));
    }

    @Test
    @DisplayName("Cliente identificado segue o fluxo normal de reserva e não acessa rotas administrativas")
    void reservaAposIdentificacao() throws Exception {
        String token = mapper.readTree(identificar("Maria Souza", telefoneNovo()).andReturn().getResponse().getContentAsString())
                .get("token").asText();
        criarMesa(4);

        criarReserva(token, AMANHA, "19:00", 2).andExpect(status().isCreated());
        consultar(token, "/api/reservas/minhas").andExpect(status().isOk()).andExpect(jsonPath("$[0].clienteNome").value("Maria Souza"));
        consultar(token, "/api/admin/produtos").andExpect(status().isForbidden());
    }
}
