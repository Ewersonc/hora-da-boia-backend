package br.com.horadaboia;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;

/** Cardápio: carga inicial, consulta pública e gestão pelo administrador. */
class CardapioIntegracaoTests extends TesteIntegracaoBase {

    /** Cabeçalho mínimo de um PNG: basta para a API reconhecer o tipo. */
    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};

    private ResultActions enviarProduto(HttpMethod metodo, String url, String token, Map<String, Object> dados,
                                        MockMultipartFile foto) throws Exception {
        var requisicao = multipart(metodo, url)
                .file(new MockMultipartFile("dados", "", MediaType.APPLICATION_JSON_VALUE,
                        json(dados).getBytes(StandardCharsets.UTF_8)));
        if (foto != null) {
            requisicao.file(foto);
        }
        if (token != null) {
            requisicao.header("Authorization", bearer(token));
        }
        return mvc.perform(requisicao);
    }

    private Map<String, Object> dadosDe(String nome, String preco, String categoria) {
        return Map.of("nome", nome, "descricao", "Descrição de teste", "preco", new java.math.BigDecimal(preco),
                "categoria", categoria);
    }

    private long criarProduto(String nome, String categoria, MockMultipartFile foto) throws Exception {
        ResultActions r = enviarProduto(HttpMethod.POST, "/api/admin/produtos", tokenAdmin(),
                dadosDe(nome, "25.50", categoria), foto).andExpect(status().isCreated());
        return idDaReserva(r);
    }

    private String nomeUnico() {
        return "Teste " + UUID.randomUUID().toString().substring(0, 8);
    }

    @Test
    @DisplayName("Carga inicial: 13 pratos, 5 sobremesas e 10 bebidas")
    void cargaInicial() {
        Integer pratos = jdbc.queryForObject(
                "SELECT COUNT(*) FROM produto WHERE chave_seed IS NOT NULL AND categoria = 'PRATO'", Integer.class);
        Integer bebidas = jdbc.queryForObject(
                "SELECT COUNT(*) FROM produto WHERE chave_seed IS NOT NULL AND categoria = 'BEBIDA'", Integer.class);
        Integer sobremesas = jdbc.queryForObject(
                "SELECT COUNT(*) FROM produto WHERE chave_seed IS NOT NULL AND categoria = 'SOBREMESA'", Integer.class);
        assertThat(pratos).isEqualTo(13);
        assertThat(sobremesas).isEqualTo(5);
        assertThat(bebidas).isEqualTo(10);
    }

    @Test
    @DisplayName("Carga inicial é idempotente e não sobrescreve edições do administrador")
    void cargaInicialNaoSobrescreve() {
        jdbc.update("UPDATE produto SET preco = 99.99 WHERE chave_seed = 'baiao-de-dois'");
        jdbc.update("INSERT INTO produto (chave_seed, nome, descricao, preco, categoria) VALUES "
                + "('baiao-de-dois', 'Outro nome', 'Outra descrição', 1.00, 'PRATO') "
                + "ON DUPLICATE KEY UPDATE chave_seed = chave_seed");

        Integer total = jdbc.queryForObject("SELECT COUNT(*) FROM produto WHERE chave_seed = 'baiao-de-dois'", Integer.class);
        var preco = jdbc.queryForObject("SELECT preco FROM produto WHERE chave_seed = 'baiao-de-dois'", java.math.BigDecimal.class);
        assertThat(total).isEqualTo(1);
        assertThat(preco).isEqualByComparingTo("99.99");
        jdbc.update("UPDATE produto SET preco = 42.90 WHERE chave_seed = 'baiao-de-dois'");
    }

    @Test
    @DisplayName("Cardápio é público e separa pratos de bebidas")
    void cardapioPublico() throws Exception {
        consultar(null, "/api/cardapio")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pratos.length()", greaterThanOrEqualTo(13)))
                .andExpect(jsonPath("$.sobremesas.length()", greaterThanOrEqualTo(5)))
                .andExpect(jsonPath("$.bebidas.length()", greaterThanOrEqualTo(10)))
                .andExpect(jsonPath("$.pratos[0].fotoUrl").isNotEmpty())
                .andExpect(jsonPath("$.pratos[0].preco").isNumber());
    }

    @Test
    @DisplayName("Rotas administrativas do cardápio exigem administrador")
    void rotasProtegidas() throws Exception {
        Map<String, Object> dados = dadosDe(nomeUnico(), "10.00", "PRATO");
        enviarProduto(HttpMethod.POST, "/api/admin/produtos", null, dados, null).andExpect(status().isUnauthorized());
        enviarProduto(HttpMethod.POST, "/api/admin/produtos", cadastrarCliente(), dados, null).andExpect(status().isForbidden());
        enviarProduto(HttpMethod.POST, "/api/admin/produtos", criarAtendenteEEntrar(), dados, null).andExpect(status().isForbidden());
        consultar(cadastrarCliente(), "/api/admin/produtos").andExpect(status().isForbidden());
        mvc.perform(delete("/api/admin/produtos/1")).andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("Administrador cria, edita, desativa e exclui; a Home (GET /api/cardapio) reflete cada mudança")
    void ciclo() throws Exception {
        String nome = nomeUnico();
        long id = criarProduto(nome, "BEBIDA", new MockMultipartFile("foto", "f.png", "image/png", PNG));

        consultar(null, "/api/cardapio").andExpect(jsonPath("$.bebidas[?(@.nome=='" + nome + "')]").exists());
        consultar(null, "/api/produtos/" + id + "/foto").andExpect(status().isOk()).andExpect(content().contentType("image/png"));

        enviarProduto(HttpMethod.PUT, "/api/admin/produtos/" + id, tokenAdmin(), dadosDe(nome, "31.90", "BEBIDA"), null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.preco").value(31.90));
        consultar(null, "/api/cardapio").andExpect(jsonPath("$.bebidas[?(@.nome=='" + nome + "')].preco").value(31.90));

        mvc.perform(patch("/api/admin/produtos/" + id + "/situacao").header("Authorization", bearer(tokenAdmin()))
                .contentType(MediaType.APPLICATION_JSON).content(json(Map.of("ativo", false)))).andExpect(status().isOk());
        consultar(null, "/api/cardapio").andExpect(jsonPath("$.bebidas[?(@.nome=='" + nome + "')]").isEmpty());
        consultar(tokenAdmin(), "/api/admin/produtos").andExpect(jsonPath("$[?(@.nome=='" + nome + "')]").exists());

        mvc.perform(delete("/api/admin/produtos/" + id).header("Authorization", bearer(tokenAdmin())))
                .andExpect(status().isNoContent());
        consultar(null, "/api/produtos/" + id + "/foto").andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("Preço inválido, nome repetido e arquivo que não é imagem são recusados")
    void validacoes() throws Exception {
        String admin = tokenAdmin();
        enviarProduto(HttpMethod.POST, "/api/admin/produtos", admin, dadosDe(nomeUnico(), "0", "PRATO"), null)
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensagem").value(containsString("preço")));
        enviarProduto(HttpMethod.POST, "/api/admin/produtos", admin, dadosDe(nomeUnico(), "10.999", "PRATO"), null)
                .andExpect(status().isBadRequest());

        String nome = nomeUnico();
        criarProduto(nome, "PRATO", null);
        enviarProduto(HttpMethod.POST, "/api/admin/produtos", admin, dadosDe(nome, "12.00", "PRATO"), null)
                .andExpect(status().isConflict());

        enviarProduto(HttpMethod.POST, "/api/admin/produtos", admin, dadosDe(nomeUnico(), "12.00", "PRATO"),
                new MockMultipartFile("foto", "x.png", "image/png", "isto não é uma imagem".getBytes(StandardCharsets.UTF_8)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.mensagem").value(containsString("JPEG, PNG ou WebP")));
    }

    @Test
    @DisplayName("Sobremesa é uma categoria própria, com foto padrão própria")
    void sobremesa() throws Exception {
        String nome = nomeUnico();
        long id = criarProduto(nome, "SOBREMESA", null);

        consultar(null, "/api/cardapio")
                .andExpect(jsonPath("$.sobremesas[?(@.nome=='" + nome + "')].fotoUrl").value("/imagens/padrao-sobremesa.svg"))
                .andExpect(jsonPath("$.pratos[?(@.nome=='" + nome + "')]").isEmpty());
        mvc.perform(delete("/api/admin/produtos/" + id).header("Authorization", bearer(tokenAdmin())));
    }

    @Test
    @DisplayName("Remover a foto enviada volta para a foto padrão")
    void removerFoto() throws Exception {
        String nome = nomeUnico();
        long id = criarProduto(nome, "PRATO", new MockMultipartFile("foto", "f.png", "image/png", PNG));
        Map<String, Object> dados = new java.util.HashMap<>(dadosDe(nome, "25.50", "PRATO"));
        dados.put("removerFoto", true);

        enviarProduto(HttpMethod.PUT, "/api/admin/produtos/" + id, tokenAdmin(), dados, null)
                .andExpect(status().isOk()).andExpect(jsonPath("$.fotoUrl").value("/imagens/padrao-prato.svg"));
        consultar(null, "/api/produtos/" + id + "/foto").andExpect(status().isNotFound());
        mvc.perform(delete("/api/admin/produtos/" + id).header("Authorization", bearer(tokenAdmin())));
    }
}
