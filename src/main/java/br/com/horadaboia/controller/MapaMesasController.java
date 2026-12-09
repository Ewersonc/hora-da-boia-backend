package br.com.horadaboia.controller;

import java.time.LocalDateTime;

import br.com.horadaboia.dto.MapaMesasResponse;
import br.com.horadaboia.service.MapaMesasService;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Mapa das mesas para a equipe. Sem parâmetro, mostra o momento atual. */
@RestController
@RequestMapping("/api/atendimento/mapa-mesas")
@PreAuthorize("hasAnyRole('ATENDENTE', 'ADMINISTRADOR')")
public class MapaMesasController {

    private final MapaMesasService mapaMesasService;

    public MapaMesasController(MapaMesasService mapaMesasService) {
        this.mapaMesasService = mapaMesasService;
    }

    @GetMapping
    public MapaMesasResponse mapa(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime momento) {
        return mapaMesasService.mapa(momento);
    }
}
