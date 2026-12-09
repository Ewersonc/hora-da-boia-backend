package br.com.horadaboia.dto;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.core.io.ClassPathResource;

/**
 * Foto padrão de um produto da carga inicial. Para trocar a ilustração por uma foto real, basta colocar
 * em src/main/resources/static/imagens/cardapio/ um arquivo com o mesmo nome (ex.: baiao-de-dois.jpg):
 * jpg, jpeg, webp ou png têm prioridade sobre o .svg. Vale após reiniciar a aplicação.
 */
final class FotosPadrao {

    private static final List<String> EXTENSOES = List.of(".jpg", ".jpeg", ".webp", ".png");
    private static final Map<String, String> CACHE = new ConcurrentHashMap<>();

    private FotosPadrao() {
    }

    static String resolver(String caminho) {
        return CACHE.computeIfAbsent(caminho, c -> {
            int ponto = c.lastIndexOf('.');
            String base = ponto < 0 ? c : c.substring(0, ponto);
            for (String extensao : EXTENSOES) {
                if (new ClassPathResource("static" + base + extensao).exists()) {
                    return base + extensao;
                }
            }
            return c;
        });
    }
}
