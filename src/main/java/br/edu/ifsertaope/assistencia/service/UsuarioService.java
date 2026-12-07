package br.edu.ifsertaope.assistencia.service;

import org.springframework.data.domain.Pageable;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifsertaope.assistencia.dto.AlteracaoSenhaRequest;
import br.edu.ifsertaope.assistencia.dto.PaginaResponse;
import br.edu.ifsertaope.assistencia.dto.UsuarioAtualizacaoRequest;
import br.edu.ifsertaope.assistencia.dto.UsuarioRequest;
import br.edu.ifsertaope.assistencia.dto.UsuarioResponse;
import br.edu.ifsertaope.assistencia.exception.ConflitoException;
import br.edu.ifsertaope.assistencia.exception.RecursoNaoEncontradoException;
import br.edu.ifsertaope.assistencia.exception.RegraNegocioException;
import br.edu.ifsertaope.assistencia.mapper.UsuarioMapper;
import br.edu.ifsertaope.assistencia.model.Perfil;
import br.edu.ifsertaope.assistencia.model.Usuario;
import br.edu.ifsertaope.assistencia.repository.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public UsuarioResponse criar(UsuarioRequest request) {
        return UsuarioMapper.paraResponse(cadastrar(request.nome(), request.login(), request.senha(), request.perfil()));
    }

    @Transactional
    public boolean criarGerenteInicialSeNecessario(String nome, String login, String senha) {
        if (usuarioRepository.count() > 0) {
            return false;
        }
        if (senha == null || senha.isBlank()) {
            throw new IllegalStateException(
                    "Nenhum usuário cadastrado: defina ADMIN_PASSWORD para criar o gerente inicial.");
        }
        cadastrar(nome, login, senha, Perfil.GERENTE);
        return true;
    }

    public PaginaResponse<UsuarioResponse> listar(Pageable pageable) {
        return PaginaResponse.de(usuarioRepository.findAll(pageable), UsuarioMapper::paraResponse);
    }

    public UsuarioResponse buscar(Long id) {
        return UsuarioMapper.paraResponse(obter(id));
    }

    public UsuarioResponse buscarPorLogin(String login) {
        return UsuarioMapper.paraResponse(obterPorLogin(login));
    }

    @Transactional
    public UsuarioResponse atualizar(Long id, UsuarioAtualizacaoRequest request, String loginResponsavel) {
        Usuario usuario = obter(id);
        boolean ativo = request.ativo() == null ? usuario.isAtivo() : request.ativo();
        validarGerenteRestante(usuario, request.perfil(), ativo, loginResponsavel);

        usuario.setNome(request.nome().trim());
        usuario.setPerfil(request.perfil());
        usuario.setAtivo(ativo);
        usuario.desbloquear();
        return UsuarioMapper.paraResponse(usuario);
    }

    @Transactional
    public void desativar(Long id, String loginResponsavel) {
        Usuario usuario = obter(id);
        validarGerenteRestante(usuario, usuario.getPerfil(), false, loginResponsavel);
        usuario.setAtivo(false);
    }

    @Transactional
    public void alterarSenha(String login, AlteracaoSenhaRequest request) {
        Usuario usuario = obterPorLogin(login);
        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenhaHash())) {
            throw new RegraNegocioException("A senha atual não confere.");
        }
        if (passwordEncoder.matches(request.novaSenha(), usuario.getSenhaHash())) {
            throw new RegraNegocioException("A nova senha deve ser diferente da senha atual.");
        }
        usuario.setSenhaHash(passwordEncoder.encode(request.novaSenha()));
        usuario.renovarCredenciais();
    }

    private void validarGerenteRestante(Usuario usuario, Perfil novoPerfil, boolean ativo, String loginResponsavel) {
        boolean perdeGerencia = usuario.getPerfil() == Perfil.GERENTE && usuario.isAtivo()
                && (novoPerfil != Perfil.GERENTE || !ativo);
        if (!perdeGerencia) {
            return;
        }
        if (usuario.getLogin().equalsIgnoreCase(loginResponsavel)) {
            throw new RegraNegocioException(
                    "Você não pode desativar a própria conta nem remover o próprio perfil de gerente.");
        }
        if (usuarioRepository.countByPerfilAndAtivoTrue(Perfil.GERENTE) <= 1) {
            throw new RegraNegocioException("O sistema precisa manter pelo menos um gerente ativo.");
        }
    }

    private Usuario obter(Long id) {
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário com id " + id + " não encontrado."));
    }

    private Usuario obterPorLogin(String login) {
        return usuarioRepository.findByLoginIgnoreCase(login)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Usuário " + login + " não encontrado."));
    }

    private Usuario cadastrar(String nome, String login, String senha, Perfil perfil) {
        if (usuarioRepository.existsByLoginIgnoreCase(UsuarioMapper.normalizarLogin(login))) {
            throw new ConflitoException("Já existe um usuário com este login.");
        }
        Usuario usuario = UsuarioMapper.paraEntidade(nome, login, passwordEncoder.encode(senha), perfil);
        return usuarioRepository.save(usuario);
    }
}
