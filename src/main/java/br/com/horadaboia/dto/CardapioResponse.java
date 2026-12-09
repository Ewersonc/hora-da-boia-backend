package br.com.horadaboia.dto;

import java.util.List;

public record CardapioResponse(List<ProdutoResponse> pratos, List<ProdutoResponse> sobremesas, List<ProdutoResponse> bebidas) {
}
