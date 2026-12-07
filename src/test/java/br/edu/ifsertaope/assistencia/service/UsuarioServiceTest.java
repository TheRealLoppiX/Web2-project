package br.edu.ifsertaope.assistencia.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.edu.ifsertaope.assistencia.dto.AlteracaoSenhaRequest;
import br.edu.ifsertaope.assistencia.dto.UsuarioAtualizacaoRequest;
import br.edu.ifsertaope.assistencia.dto.UsuarioRequest;
import br.edu.ifsertaope.assistencia.dto.UsuarioResponse;
import br.edu.ifsertaope.assistencia.exception.ConflitoException;
import br.edu.ifsertaope.assistencia.exception.RecursoNaoEncontradoException;
import br.edu.ifsertaope.assistencia.exception.RegraNegocioException;
import br.edu.ifsertaope.assistencia.model.Perfil;
import br.edu.ifsertaope.assistencia.model.Usuario;
import br.edu.ifsertaope.assistencia.repository.UsuarioRepository;

@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    private static final PasswordEncoder ENCODER = new BCryptPasswordEncoder(4);
    private static final Instant AGORA = Instant.parse("2026-12-07T13:00:00Z");

    @Mock
    private UsuarioRepository usuarioRepository;

    private UsuarioService service;

    @BeforeEach
    void configurar() {
        service = new UsuarioService(usuarioRepository, ENCODER);
    }

    private Usuario salvo() {
        ArgumentCaptor<Usuario> captor = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarioRepository).save(captor.capture());
        return captor.getValue();
    }

    private static Usuario novo(long id, String login, Perfil perfil) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNome("Usuário " + login);
        usuario.setLogin(login);
        usuario.setPerfil(perfil);
        usuario.setSenhaHash(ENCODER.encode("senha-atual-123"));
        return usuario;
    }

    private Usuario existente(long id, String login, Perfil perfil) {
        Usuario usuario = novo(id, login, perfil);
        when(usuarioRepository.findById(id)).thenReturn(Optional.of(usuario));
        return usuario;
    }

    private Usuario logado(String login) {
        Usuario usuario = novo(2L, login, Perfil.ATENDENTE);
        when(usuarioRepository.findByLoginIgnoreCase(login)).thenReturn(Optional.of(usuario));
        return usuario;
    }

    @Test
    void criaUsuarioComSenhaCriptografadaELoginNormalizado() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        UsuarioResponse resposta = service.criar(
                new UsuarioRequest("Carla", " Carla.Atendimento ", "senha-segura-123", Perfil.ATENDENTE));

        Usuario usuario = salvo();
        assertThat(usuario.getSenhaHash()).isNotEqualTo("senha-segura-123");
        assertThat(ENCODER.matches("senha-segura-123", usuario.getSenhaHash())).isTrue();
        assertThat(resposta.login()).isEqualTo("carla.atendimento");
        assertThat(resposta.ativo()).isTrue();
        assertThat(resposta.bloqueadoAte()).isNull();
    }

    @Test
    void loginDuplicadoRetornaConflito() {
        when(usuarioRepository.existsByLoginIgnoreCase("carla")).thenReturn(true);

        assertThatThrownBy(() -> service.criar(new UsuarioRequest("Carla", "carla", "senha-segura-123",
                Perfil.TECNICO)))
                .isInstanceOf(ConflitoException.class)
                .hasMessage("Já existe um usuário com este login.");
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void criaGerenteInicialQuandoNaoHaUsuarios() {
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(inv -> inv.getArgument(0));

        assertThat(service.criarGerenteInicialSeNecessario("Gerente", "gerente", "senha-inicial")).isTrue();
        assertThat(salvo().getPerfil()).isEqualTo(Perfil.GERENTE);
    }

    @Test
    void naoRecriaGerenteQuandoJaExistemUsuarios() {
        when(usuarioRepository.count()).thenReturn(3L);

        assertThat(service.criarGerenteInicialSeNecessario("Gerente", "gerente", null)).isFalse();
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void exigeSenhaDoGerenteInicialQuandoBancoVazio() {
        assertThatThrownBy(() -> service.criarGerenteInicialSeNecessario("Gerente", "gerente", " "))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");
    }

    @Test
    void atualizarMudaPerfilEDesbloqueiaAConta() {
        Usuario usuario = existente(2L, "carla", Perfil.ATENDENTE);
        usuario.setTentativasFalhas(3);
        usuario.setBloqueadoAte(AGORA.plusSeconds(600));

        UsuarioResponse resposta = service.atualizar(2L,
                new UsuarioAtualizacaoRequest(" Carla Souza ", Perfil.TECNICO, null), "gerente");

        assertThat(resposta.nome()).isEqualTo("Carla Souza");
        assertThat(resposta.perfil()).isEqualTo(Perfil.TECNICO);
        assertThat(resposta.ativo()).isTrue();
        assertThat(usuario.getBloqueadoAte()).isNull();
        assertThat(usuario.getTentativasFalhas()).isZero();
    }

    @Test
    void atualizarPodeReativarUsuario() {
        Usuario usuario = existente(2L, "carla", Perfil.ATENDENTE);
        usuario.setAtivo(false);

        service.atualizar(2L, new UsuarioAtualizacaoRequest("Carla", Perfil.ATENDENTE, true), "gerente");

        assertThat(usuario.isAtivo()).isTrue();
    }

    @Test
    void gerenteNaoRemoveOProprioPerfil() {
        existente(1L, "gerente", Perfil.GERENTE);

        assertThatThrownBy(() -> service.atualizar(1L,
                new UsuarioAtualizacaoRequest("Gerente", Perfil.ATENDENTE, null), "GERENTE"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("própria conta");
    }

    @Test
    void gerenteNaoDesativaAPropriaConta() {
        existente(1L, "gerente", Perfil.GERENTE);

        assertThatThrownBy(() -> service.desativar(1L, "gerente"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("própria conta");
    }

    @Test
    void naoPermiteFicarSemGerenteAtivo() {
        existente(5L, "outro.gerente", Perfil.GERENTE);
        when(usuarioRepository.countByPerfilAndAtivoTrue(Perfil.GERENTE)).thenReturn(1L);

        assertThatThrownBy(() -> service.desativar(5L, "gerente"))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("O sistema precisa manter pelo menos um gerente ativo.");
    }

    @Test
    void desativaOutroGerenteQuandoRestaOutro() {
        Usuario outro = existente(5L, "outro.gerente", Perfil.GERENTE);
        when(usuarioRepository.countByPerfilAndAtivoTrue(Perfil.GERENTE)).thenReturn(2L);

        service.desativar(5L, "gerente");

        assertThat(outro.isAtivo()).isFalse();
    }

    @Test
    void usuarioInexistenteRetornaNaoEncontrado() {
        when(usuarioRepository.findById(9L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.buscar(9L))
                .isInstanceOf(RecursoNaoEncontradoException.class)
                .hasMessage("Usuário com id 9 não encontrado.");
    }

    @Test
    void trocaDeSenhaGravaNovoHashEMarcaAlteracao() {
        Usuario usuario = logado("carla");

        service.alterarSenha("carla", new AlteracaoSenhaRequest("senha-atual-123", "nova-senha-456"));

        assertThat(ENCODER.matches("nova-senha-456", usuario.getSenhaHash())).isTrue();
        assertThat(usuario.getVersaoCredenciais()).isEqualTo(1);
    }

    @Test
    void trocaDeSenhaExigeASenhaAtualCorreta() {
        Usuario usuario = logado("carla");

        assertThatThrownBy(() -> service.alterarSenha("carla",
                new AlteracaoSenhaRequest("senha-errada", "nova-senha-456")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("A senha atual não confere.");
        assertThat(usuario.getVersaoCredenciais()).isZero();
    }

    @Test
    void novaSenhaDeveSerDiferenteDaAtual() {
        Usuario usuario = logado("carla");

        assertThatThrownBy(() -> service.alterarSenha("carla",
                new AlteracaoSenhaRequest("senha-atual-123", "senha-atual-123")))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessage("A nova senha deve ser diferente da senha atual.");
    }
}
