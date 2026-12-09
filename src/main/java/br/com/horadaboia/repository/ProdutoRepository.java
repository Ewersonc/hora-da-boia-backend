package br.com.horadaboia.repository;

import java.util.List;

import br.com.horadaboia.model.CategoriaProduto;
import br.com.horadaboia.model.Produto;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ProdutoRepository extends JpaRepository<Produto, Long> {

    List<Produto> findByCategoriaAndAtivoTrueOrderByNomeAsc(CategoriaProduto categoria);

    List<Produto> findAllByOrderByCategoriaAscNomeAsc();

    boolean existsByNomeIgnoreCaseAndCategoria(String nome, CategoriaProduto categoria);

    boolean existsByNomeIgnoreCaseAndCategoriaAndIdNot(String nome, CategoriaProduto categoria, Long id);
}
