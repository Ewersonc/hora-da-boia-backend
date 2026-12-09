package br.com.horadaboia.repository;

import java.util.List;

import br.com.horadaboia.model.Avaliacao;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {

    boolean existsByReservaId(Long reservaId);

    @Query("select a from Avaliacao a join fetch a.reserva where a.cliente.id = :clienteId order by a.criadoEm desc")
    List<Avaliacao> doCliente(@Param("clienteId") Long clienteId);

    /** Mais recentes primeiro; nota nula traz todas. */
    @Query("""
            select a from Avaliacao a join fetch a.reserva join fetch a.cliente
            where (:nota is null or a.nota = :nota)
            order by a.criadoEm desc, a.id desc
            """)
    List<Avaliacao> historico(@Param("nota") Integer nota);

    @Query("select a.nota, count(a) from Avaliacao a group by a.nota")
    List<Object[]> contagemPorNota();
}
