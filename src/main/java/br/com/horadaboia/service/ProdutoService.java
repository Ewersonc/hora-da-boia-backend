package br.com.horadaboia.service;

import java.io.IOException;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import br.com.horadaboia.dto.CardapioResponse;
import br.com.horadaboia.dto.ProdutoRequest;
import br.com.horadaboia.dto.ProdutoResponse;
import br.com.horadaboia.exception.RecursoNaoEncontradoException;
import br.com.horadaboia.exception.RegraNegocioException;
import br.com.horadaboia.exception.RequisicaoInvalidaException;
import br.com.horadaboia.model.CategoriaProduto;
import br.com.horadaboia.model.Produto;
import br.com.horadaboia.model.ProdutoFoto;
import br.com.horadaboia.repository.ProdutoFotoRepository;
import br.com.horadaboia.repository.ProdutoRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

/** Cardápio: consulta pública dos produtos ativos e gestão completa pelo administrador. */
@Service
public class ProdutoService {

    static final long TAMANHO_MAXIMO_FOTO = 2L * 1024 * 1024;

    private final ProdutoRepository produtoRepository;
    private final ProdutoFotoRepository fotoRepository;
    private final Clock clock;

    public ProdutoService(ProdutoRepository produtoRepository, ProdutoFotoRepository fotoRepository, Clock clock) {
        this.produtoRepository = produtoRepository;
        this.fotoRepository = fotoRepository;
        this.clock = clock;
    }

    // ------------------------------------------------------------------ consulta

    @Transactional(readOnly = true)
    public CardapioResponse cardapio() {
        return new CardapioResponse(ativos(CategoriaProduto.PRATO), ativos(CategoriaProduto.SOBREMESA), ativos(CategoriaProduto.BEBIDA));
    }

    private List<ProdutoResponse> ativos(CategoriaProduto categoria) {
        return produtoRepository.findByCategoriaAndAtivoTrueOrderByNomeAsc(categoria).stream()
                .map(ProdutoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listarTodos() {
        return produtoRepository.findAllByOrderByCategoriaAscNomeAsc().stream().map(ProdutoResponse::de).toList();
    }

    @Transactional(readOnly = true)
    public ProdutoFoto buscarFoto(Long id) {
        return fotoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Foto não encontrada."));
    }

    // ------------------------------------------------------------------ administração

    @Transactional
    public ProdutoResponse criar(ProdutoRequest r, MultipartFile foto) {
        String nome = r.nome().trim();
        if (produtoRepository.existsByNomeIgnoreCaseAndCategoria(nome, r.categoria())) {
            throw new RegraNegocioException("Já existe um produto com esse nome nesta categoria.");
        }
        byte[] bytes = lerFoto(foto);

        LocalDateTime agora = LocalDateTime.now(clock);
        Produto produto = new Produto();
        preencher(produto, r, nome);
        produto.setAtivo(r.ativo() == null || r.ativo());
        produto.setCriadoEm(agora);
        produto.setAtualizadoEm(agora);
        produto.setFotoEnviada(bytes != null);
        produto = produtoRepository.save(produto);
        if (bytes != null) {
            fotoRepository.save(new ProdutoFoto(produto.getId(), detectarTipo(bytes), bytes));
        }
        return ProdutoResponse.de(produto);
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest r, MultipartFile foto) {
        Produto produto = buscar(id);
        String nome = r.nome().trim();
        if (produtoRepository.existsByNomeIgnoreCaseAndCategoriaAndIdNot(nome, r.categoria(), id)) {
            throw new RegraNegocioException("Já existe um produto com esse nome nesta categoria.");
        }
        byte[] bytes = lerFoto(foto);

        preencher(produto, r, nome);
        if (r.ativo() != null) {
            produto.setAtivo(r.ativo());
        }
        if (bytes != null) {
            fotoRepository.save(new ProdutoFoto(id, detectarTipo(bytes), bytes));
            produto.setFotoEnviada(true);
        } else if (Boolean.TRUE.equals(r.removerFoto()) && produto.isFotoEnviada()) {
            fotoRepository.deleteById(id);
            produto.setFotoEnviada(false);
        }
        produto.setAtualizadoEm(LocalDateTime.now(clock));
        return ProdutoResponse.de(produto);
    }

    @Transactional
    public ProdutoResponse alterarSituacao(Long id, boolean ativo) {
        Produto produto = buscar(id);
        produto.setAtivo(ativo);
        produto.setAtualizadoEm(LocalDateTime.now(clock));
        return ProdutoResponse.de(produto);
    }

    /** Exclusão definitiva. Nenhuma reserva depende do cardápio; para só esconder, use a desativação. */
    @Transactional
    public void excluir(Long id) {
        produtoRepository.delete(buscar(id));
    }

    // ------------------------------------------------------------------ internos

    private void preencher(Produto produto, ProdutoRequest r, String nome) {
        produto.setNome(nome);
        produto.setDescricao(r.descricao().trim());
        produto.setPreco(r.preco());
        produto.setCategoria(r.categoria());
    }

    private Produto buscar(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto não encontrado."));
    }

    /** Lê e valida a foto. Devolve null quando nenhuma foto foi enviada. O tipo é conferido pelo conteúdo, não pelo cabeçalho. */
    private byte[] lerFoto(MultipartFile foto) {
        if (foto == null || foto.isEmpty()) {
            return null;
        }
        if (foto.getSize() > TAMANHO_MAXIMO_FOTO) {
            throw new RequisicaoInvalidaException("A foto deve ter no máximo 2 MB.");
        }
        byte[] bytes;
        try {
            bytes = foto.getBytes();
        } catch (IOException ex) {
            throw new RequisicaoInvalidaException("Não foi possível ler a foto enviada.");
        }
        if (detectarTipo(bytes) == null) {
            throw new RequisicaoInvalidaException("A foto deve ser uma imagem JPEG, PNG ou WebP.");
        }
        return bytes;
    }

    static String detectarTipo(byte[] b) {
        if (b.length >= 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF) {
            return "image/jpeg";
        }
        if (b.length >= 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G') {
            return "image/png";
        }
        if (b.length >= 12 && b[0] == 'R' && b[1] == 'I' && b[2] == 'F' && b[3] == 'F'
                && b[8] == 'W' && b[9] == 'E' && b[10] == 'B' && b[11] == 'P') {
            return "image/webp";
        }
        return null;
    }
}
