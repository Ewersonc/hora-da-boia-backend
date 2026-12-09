package br.com.horadaboia.repository;

import br.com.horadaboia.model.ProdutoFoto;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProdutoFotoRepository extends JpaRepository<ProdutoFoto, Long> {
}
