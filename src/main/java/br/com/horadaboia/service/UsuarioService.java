package br.com.horadaboia.service;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;

import br.com.horadaboia.dto.AtendenteRequest;
import br.com.horadaboia.dto.CadastroRequest;
import br.com.horadaboia.exception.RecursoNaoEncontradoException;
import br.com.horadaboia.exception.RegraNegocioException;
import br.com.horadaboia.model.Perfil;
import br.com.horadaboia.model.Usuario;
import br.com.horadaboia.repository.UsuarioRepository;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Cadastro de clientes (RF01) e gestão de atendentes (RF04). */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    @Transactional
    public Usuario cadastrarCliente(CadastroRequest r) {
        return criar(r.nome(), r.email(), r.telefone(), r.senha(), Perfil.CLIENTE);
    }

    /**
     * Identifica o cliente pelo telefone: devolve o cadastro existente ou cria um novo (sem e-mail e sem senha).
     * Contas criadas com e-mail e senha não são acessadas só pelo telefone: o cliente deve entrar com a senha.
     */
    @Transactional
    public Usuario identificarCliente(String nome, String telefoneInformado) {
        String digitos = Telefone.validar(telefoneInformado);
        var existente = usuarioRepository.findFirstByPerfilAndTelefoneNormalizadoOrderByIdAsc(Perfil.CLIENTE, digitos);
        if (existente.isPresent()) {
            Usuario cliente = existente.get();
            if (!cliente.isAtivo()) {
                throw new RegraNegocioException("Este cadastro está desativado. Fale com o restaurante.");
            }
            if (cliente.getSenhaHash() != null) {
                throw new RegraNegocioException("Este telefone já tem uma conta com e-mail e senha. Use a tela de acesso para entrar.");
            }
            return cliente;
        }
        Usuario cliente = new Usuario();
        cliente.setNome(nome.trim());
        cliente.setTelefone(Telefone.formatar(digitos));
        cliente.setTelefoneNormalizado(digitos);
        cliente.setPerfil(Perfil.CLIENTE);
        cliente.setAtivo(true);
        cliente.setCriadoEm(LocalDateTime.now(clock));
        return usuarioRepository.save(cliente);
    }

    @Transactional
    public Usuario criarAtendente(AtendenteRequest r) {
        if (r.senha() == null || r.senha().isBlank()) {
            throw new RegraNegocioException("Informe a senha inicial do atendente.");
        }
        return criar(r.nome(), r.email(), r.telefone(), r.senha(), Perfil.ATENDENTE);
    }

    @Transactional
    public Usuario criarAdministrador(String nome, String email, String senha) {
        return criar(nome, email, null, senha, Perfil.ADMINISTRADOR);
    }

    @Transactional(readOnly = true)
    public List<Usuario> listarAtendentes() {
        return usuarioRepository.findByPerfilOrderByNomeAsc(Perfil.ATENDENTE);
    }

    @Transactional
    public Usuario atualizarAtendente(Long id, AtendenteRequest r) {
        Usuario atendente = buscarAtendente(id);
        String email = normalizar(r.email());
        if (!email.equals(atendente.getEmail()) && usuarioRepository.existsByEmail(email)) {
            throw new RegraNegocioException("E-mail já utilizado.");
        }
        atendente.setNome(r.nome().trim());
        atendente.setEmail(email);
        String telefoneValido = telefoneOpcional(r.telefone());
        atendente.setTelefone(telefoneValido);
        atendente.setTelefoneNormalizado(telefoneValido == null ? null : Telefone.somenteDigitos(telefoneValido));
        if (r.senha() != null && !r.senha().isBlank()) {
            atendente.setSenhaHash(passwordEncoder.encode(r.senha()));
        }
        if (r.ativo() != null) {
            atendente.setAtivo(r.ativo());
        }
        return atendente;
    }

    @Transactional
    public Usuario desativarAtendente(Long id) {
        Usuario atendente = buscarAtendente(id);
        atendente.setAtivo(false);
        return atendente;
    }

    private Usuario buscarAtendente(Long id) {
        return usuarioRepository.findById(id)
                .filter(u -> u.getPerfil() == Perfil.ATENDENTE)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atendente não encontrado."));
    }

    private Usuario criar(String nome, String email, String telefone, String senha, Perfil perfil) {
        String emailNormalizado = normalizar(email);
        if (usuarioRepository.existsByEmail(emailNormalizado)) {
            throw new RegraNegocioException("E-mail já utilizado.");
        }
        String telefoneValido = telefoneOpcional(telefone);
        Usuario usuario = new Usuario();
        usuario.setNome(nome.trim());
        usuario.setEmail(emailNormalizado);
        usuario.setTelefone(telefoneValido);
        usuario.setTelefoneNormalizado(telefoneValido == null ? null : Telefone.somenteDigitos(telefoneValido));
        usuario.setSenhaHash(passwordEncoder.encode(senha));
        usuario.setPerfil(perfil);
        usuario.setAtivo(true);
        usuario.setCriadoEm(LocalDateTime.now(clock));
        return usuarioRepository.save(usuario);
    }

    /** Telefone em branco vira nulo; informado, precisa ser um número brasileiro válido e fica formatado. */
    private static String telefoneOpcional(String telefone) {
        return telefone == null || telefone.isBlank() ? null : Telefone.formatar(Telefone.validar(telefone));
    }

    static String normalizar(String email) {
        return email.trim().toLowerCase();
    }
}
