package br.edu.ifsertaope.assistencia.service;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.edu.ifsertaope.assistencia.config.SegurancaProperties;
import br.edu.ifsertaope.assistencia.dto.LoginRequest;
import br.edu.ifsertaope.assistencia.dto.TokenResponse;
import br.edu.ifsertaope.assistencia.exception.CredenciaisInvalidasException;
import br.edu.ifsertaope.assistencia.mapper.UsuarioMapper;
import br.edu.ifsertaope.assistencia.model.Usuario;
import br.edu.ifsertaope.assistencia.repository.UsuarioRepository;

@Service
@Transactional(readOnly = true)
public class AutenticacaoService {

    public static final String EMISSOR = "api-pedidos-assistencia";
    public static final String CLAIM_PERFIL = "perfil";
    public static final String CLAIM_VERSAO_CREDENCIAIS = "versao_credenciais";

    private static final DateTimeFormatter HORA = DateTimeFormatter.ofPattern("HH:mm");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtEncoder jwtEncoder;
    private final SegurancaProperties propriedades;
    private final Clock clock;

    public AutenticacaoService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder,
            JwtEncoder jwtEncoder, SegurancaProperties propriedades, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtEncoder = jwtEncoder;
        this.propriedades = propriedades;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = CredenciaisInvalidasException.class)
    public TokenResponse login(LoginRequest request) {
        Instant agora = clock.instant();
        Usuario usuario = usuarioRepository.findByLoginIgnoreCase(UsuarioMapper.normalizarLogin(request.login()))
                .filter(Usuario::isAtivo)
                .orElseThrow(CredenciaisInvalidasException::new);

        if (usuario.estaBloqueado(agora)) {
            throw new CredenciaisInvalidasException(mensagemDeBloqueio(usuario));
        }
        if (!passwordEncoder.matches(request.senha(), usuario.getSenhaHash())) {
            registrarFalha(usuario, agora);
        }
        usuario.desbloquear();
        return emitirToken(usuario, agora);
    }

    private void registrarFalha(Usuario usuario, Instant agora) {
        SegurancaProperties.Login regras = propriedades.login();
        int tentativas = usuario.getBloqueadoAte() == null ? usuario.getTentativasFalhas() + 1 : 1;
        if (tentativas >= regras.maxTentativas()) {
            usuario.setTentativasFalhas(0);
            usuario.setBloqueadoAte(agora.plus(regras.bloqueio()));
            throw new CredenciaisInvalidasException(mensagemDeBloqueio(usuario));
        }
        usuario.setTentativasFalhas(tentativas);
        usuario.setBloqueadoAte(null);
        throw new CredenciaisInvalidasException();
    }

    private String mensagemDeBloqueio(Usuario usuario) {
        LocalDateTime liberacao = LocalDateTime.ofInstant(usuario.getBloqueadoAte(), clock.getZone());
        return "Conta bloqueada após " + propriedades.login().maxTentativas()
                + " tentativas de login inválidas. Tente novamente após " + liberacao.format(HORA)
                + " ou peça ao gerente para desbloquear.";
    }

    private TokenResponse emitirToken(Usuario usuario, Instant emissao) {
        Instant expiracao = emissao.plus(propriedades.jwt().expiracao());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(EMISSOR)
                .subject(usuario.getLogin())
                .issuedAt(emissao)
                .expiresAt(expiracao)
                .claim(CLAIM_PERFIL, usuario.getPerfil().name())
                .claim("nome", usuario.getNome())
                .claim(CLAIM_VERSAO_CREDENCIAIS, usuario.getVersaoCredenciais())
                .build();
        JwsHeader cabecalho = JwsHeader.with(MacAlgorithm.HS256).build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(cabecalho, claims)).getTokenValue();

        return new TokenResponse(token, "Bearer", LocalDateTime.ofInstant(expiracao, clock.getZone()),
                usuario.getLogin(), usuario.getPerfil());
    }
}
