package br.edu.ifsertaope.assistencia.config;

import java.util.List;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

import br.edu.ifsertaope.assistencia.model.Usuario;
import br.edu.ifsertaope.assistencia.repository.UsuarioRepository;
import br.edu.ifsertaope.assistencia.service.AutenticacaoService;

@Component
public class ConversorTokenUsuario implements Converter<Jwt, AbstractAuthenticationToken> {

    private final UsuarioRepository usuarioRepository;

    public ConversorTokenUsuario(UsuarioRepository usuarioRepository) {
        this.usuarioRepository = usuarioRepository;
    }

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Usuario usuario = usuarioRepository.findByLoginIgnoreCase(jwt.getSubject())
                .filter(Usuario::isAtivo)
                .filter(encontrado -> versaoDoToken(jwt) == encontrado.getVersaoCredenciais())
                .orElseThrow(() -> new InvalidBearerTokenException(
                        "Usuário inativo ou senha alterada após a emissão do token."));
        List<SimpleGrantedAuthority> perfis = List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getPerfil().name()));
        return new JwtAuthenticationToken(jwt, perfis, usuario.getLogin());
    }

    private static long versaoDoToken(Jwt jwt) {
        Object versao = jwt.getClaim(AutenticacaoService.CLAIM_VERSAO_CREDENCIAIS);
        return versao instanceof Number numero ? numero.longValue() : 0L;
    }
}
