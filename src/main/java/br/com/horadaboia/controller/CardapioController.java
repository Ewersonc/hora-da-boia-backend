package br.com.horadaboia.controller;

import java.time.Duration;

import br.com.horadaboia.dto.CardapioResponse;
import br.com.horadaboia.model.ProdutoFoto;
import br.com.horadaboia.service.ProdutoService;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** Rotas públicas do cardápio, usadas pela página inicial. */
@RestController
public class CardapioController {

    private final ProdutoService produtoService;

    public CardapioController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @GetMapping("/api/cardapio")
    public CardapioResponse cardapio() {
        return produtoService.cardapio();
    }

    @GetMapping("/api/produtos/{id}/foto")
    public ResponseEntity<byte[]> foto(@PathVariable Long id) {
        ProdutoFoto foto = produtoService.buscarFoto(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(foto.getTipoConteudo()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(30)).cachePublic())
                .body(foto.getConteudo());
    }
}
