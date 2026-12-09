package br.com.horadaboia.controller;

import java.util.List;

import br.com.horadaboia.dto.AvaliacaoRequest;
import br.com.horadaboia.dto.AvaliacaoResponse;
import br.com.horadaboia.dto.HistoricoAvaliacoesResponse;
import br.com.horadaboia.security.UsuarioAutenticado;
import br.com.horadaboia.service.AvaliacaoService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AvaliacaoController {

    private final AvaliacaoService avaliacaoService;

    public AvaliacaoController(AvaliacaoService avaliacaoService) {
        this.avaliacaoService = avaliacaoService;
    }

    @PostMapping("/api/avaliacoes")
    @PreAuthorize("hasRole('CLIENTE')")
    @ResponseStatus(HttpStatus.CREATED)
    public AvaliacaoResponse avaliar(@AuthenticationPrincipal UsuarioAutenticado autor, @Valid @RequestBody AvaliacaoRequest requisicao) {
        return avaliacaoService.avaliar(autor, requisicao);
    }

    @GetMapping("/api/avaliacoes/minhas")
    @PreAuthorize("hasRole('CLIENTE')")
    public List<AvaliacaoResponse> minhas(@AuthenticationPrincipal UsuarioAutenticado autor) {
        return avaliacaoService.minhas(autor);
    }

    @GetMapping("/api/admin/avaliacoes")
    @PreAuthorize("hasRole('ADMINISTRADOR')")
    public HistoricoAvaliacoesResponse historico(@RequestParam(required = false) Integer nota) {
        return avaliacaoService.historico(nota);
    }
}
