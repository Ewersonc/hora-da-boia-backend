package br.com.horadaboia.controller;

import java.util.List;

import br.com.horadaboia.dto.ProdutoRequest;
import br.com.horadaboia.dto.ProdutoResponse;
import br.com.horadaboia.dto.SituacaoProdutoRequest;
import br.com.horadaboia.service.ProdutoService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Gestão do cardápio. Exige o perfil ADMINISTRADOR (validado aqui no backend, não só no frontend). */
@RestController
@RequestMapping("/api/admin/produtos")
@PreAuthorize("hasRole('ADMINISTRADOR')")
public class ProdutoAdminController {

    private final ProdutoService produtoService;

    public ProdutoAdminController(ProdutoService produtoService) {
        this.produtoService = produtoService;
    }

    @GetMapping
    public List<ProdutoResponse> listar() {
        return produtoService.listarTodos();
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public ProdutoResponse criar(@Valid @RequestPart("dados") ProdutoRequest dados,
                                 @RequestPart(value = "foto", required = false) MultipartFile foto) {
        return produtoService.criar(dados, foto);
    }

    @PutMapping(path = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ProdutoResponse atualizar(@PathVariable Long id, @Valid @RequestPart("dados") ProdutoRequest dados,
                                     @RequestPart(value = "foto", required = false) MultipartFile foto) {
        return produtoService.atualizar(id, dados, foto);
    }

    @PatchMapping("/{id}/situacao")
    public ProdutoResponse alterarSituacao(@PathVariable Long id, @Valid @RequestBody SituacaoProdutoRequest requisicao) {
        return produtoService.alterarSituacao(id, requisicao.ativo());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long id) {
        produtoService.excluir(id);
    }
}
