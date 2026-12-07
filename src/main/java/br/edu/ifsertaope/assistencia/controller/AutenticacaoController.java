package br.edu.ifsertaope.assistencia.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import br.edu.ifsertaope.assistencia.dto.AlteracaoSenhaRequest;
import br.edu.ifsertaope.assistencia.dto.LoginRequest;
import br.edu.ifsertaope.assistencia.dto.TokenResponse;
import br.edu.ifsertaope.assistencia.dto.UsuarioResponse;
import br.edu.ifsertaope.assistencia.service.AutenticacaoService;
import br.edu.ifsertaope.assistencia.service.UsuarioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Autenticação", description = "Login, dados do usuário logado e troca de senha")
public class AutenticacaoController {

    private final AutenticacaoService autenticacaoService;
    private final UsuarioService usuarioService;

    public AutenticacaoController(AutenticacaoService autenticacaoService, UsuarioService usuarioService) {
        this.autenticacaoService = autenticacaoService;
        this.usuarioService = usuarioService;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Autentica o usuário e devolve o token JWT; bloqueia a conta após tentativas inválidas seguidas")
    public TokenResponse login(@Valid @RequestBody LoginRequest request) {
        return autenticacaoService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Consulta os dados do usuário logado")
    public UsuarioResponse eu(Authentication autenticacao) {
        return usuarioService.buscarPorLogin(autenticacao.getName());
    }

    @PatchMapping("/senha")
    @Operation(summary = "Troca a senha do usuário logado; tokens emitidos antes deixam de valer")
    public ResponseEntity<Void> alterarSenha(Authentication autenticacao,
            @Valid @RequestBody AlteracaoSenhaRequest request) {
        usuarioService.alterarSenha(autenticacao.getName(), request);
        return ResponseEntity.noContent().build();
    }
}
