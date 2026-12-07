package br.edu.ifsertaope.assistencia.controller;

import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaIntegrationTest {

    private static final AtomicInteger SEQUENCIA = new AtomicInteger();

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private ResultActions enviar(MockHttpServletRequestBuilder requisicao, String token, Object corpo)
            throws Exception {
        if (token != null) {
            requisicao.header(HttpHeaders.AUTHORIZATION, Autenticacao.bearer(token));
        }
        return mockMvc.perform(requisicao
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(corpo)));
    }

    private String tokenGerente() throws Exception {
        return Autenticacao.token(mockMvc, objectMapper, Autenticacao.GERENTE, Autenticacao.SENHA_GERENTE);
    }

    private record Conta(long id, String login) {
    }

    private Conta criarUsuario(String perfil) throws Exception {
        String login = perfil.toLowerCase() + SEQUENCIA.incrementAndGet();
        String resposta = enviar(post("/api/usuarios"), tokenGerente(), Map.of(
                "nome", "Usuário " + perfil, "login", login, "senha", "senha-segura-123", "perfil", perfil))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value(perfil))
                .andExpect(jsonPath("$.senha").doesNotExist())
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(resposta, "$.id");
        return new Conta(id.longValue(), login);
    }

    private String criarUsuarioELogar(String perfil) throws Exception {
        return Autenticacao.token(mockMvc, objectMapper, criarUsuario(perfil).login(), "senha-segura-123");
    }

    private ResultActions comToken(MockHttpServletRequestBuilder requisicao, String token) throws Exception {
        return mockMvc.perform(requisicao.header(HttpHeaders.AUTHORIZATION, Autenticacao.bearer(token)));
    }

    private ResultActions login(String login, String senha) throws Exception {
        return enviar(post("/api/auth/login"), null, Map.of("login", login, "senha", senha));
    }

    @Test
    void loginValidoDevolveTokenBearerComPerfil() throws Exception {
        enviar(post("/api/auth/login"), null, Map.of("login", "GERENTE", "senha", Autenticacao.SENHA_GERENTE))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(jsonPath("$.tipo").value("Bearer"))
                .andExpect(jsonPath("$.perfil").value("GERENTE"))
                .andExpect(jsonPath("$.expiraEm", notNullValue()));
    }

    @Test
    void loginComSenhaErradaRetorna401() throws Exception {
        enviar(post("/api/auth/login"), null, Map.of("login", "gerente", "senha", "errada"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro").value("Não autenticado"))
                .andExpect(jsonPath("$.mensagem").value("Login ou senha inválidos."));
    }

    @Test
    void loginSemCamposRetorna400() throws Exception {
        enviar(post("/api/auth/login"), null, Map.of())
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos.length()").value(2));
    }

    @Test
    void requisicaoSemTokenRetorna401NoFormatoPadrao() throws Exception {
        mockMvc.perform(get("/api/clientes"))
                .andExpect(status().isUnauthorized())
                .andExpect(header().string(HttpHeaders.WWW_AUTHENTICATE, "Bearer"))
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.caminho").value("/api/clientes"))
                .andExpect(jsonPath("$.mensagem").value(
                        "Autenticação necessária. Faça login em /api/auth/login e envie o token no cabeçalho Authorization."));
    }

    @Test
    void tokenAdulteradoRetorna401() throws Exception {
        String token = tokenGerente();
        String adulterado = token.substring(0, token.length() - 4) + "abcd";

        mockMvc.perform(get("/api/clientes").header(HttpHeaders.AUTHORIZATION, Autenticacao.bearer(adulterado)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Token inválido ou expirado. Faça login novamente."));
    }

    @Test
    void documentacaoSwaggerEhPublica() throws Exception {
        mockMvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void atendenteCadastraClienteMasNaoGerenciaTecnicos() throws Exception {
        String atendente = criarUsuarioELogar("ATENDENTE");

        enviar(post("/api/clientes"), atendente, Map.of(
                "nome", "Cliente do balcão", "telefone", "(87) 90000-0000", "email", "balcao@email.com"))
                .andExpect(status().isCreated());
        enviar(post("/api/tecnicos"), atendente, Map.of(
                "nome", "Técnico", "email", "tec@assistencia.com", "especialidade", "hardware"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.erro").value("Acesso negado"))
                .andExpect(jsonPath("$.mensagem").value("Seu perfil não tem permissão para esta operação."));
        enviar(put("/api/ordens-servico/1"), atendente, Map.of("laudoTecnico", "x"))
                .andExpect(status().isForbidden());
        enviar(patch("/api/ordens-servico/1/tecnico"), atendente, Map.of("tecnicoId", 1))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/usuarios").header(HttpHeaders.AUTHORIZATION, Autenticacao.bearer(atendente)))
                .andExpect(status().isForbidden());
    }

    @Test
    void tecnicoRegistraLaudoMasNaoCadastraCliente() throws Exception {
        String tecnico = criarUsuarioELogar("TECNICO");

        enviar(post("/api/clientes"), tecnico, Map.of("nome", "X", "telefone", "1", "email", "x@email.com"))
                .andExpect(status().isForbidden());
        enviar(put("/api/ordens-servico/999999"), tecnico, Map.of("laudoTecnico", "Laudo"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/clientes").header(HttpHeaders.AUTHORIZATION, Autenticacao.bearer(tecnico)))
                .andExpect(status().isOk());
    }

    @Test
    void loginDuplicadoRetorna409() throws Exception {
        enviar(post("/api/usuarios"), tokenGerente(), Map.of(
                "nome", "Outro gerente", "login", "Gerente", "senha", "senha-segura-123", "perfil", "GERENTE"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.mensagem").value("Já existe um usuário com este login."));
    }

    @Test
    void meDevolveOUsuarioLogadoSemSenha() throws Exception {
        Conta conta = criarUsuario("TECNICO");
        String token = Autenticacao.token(mockMvc, objectMapper, conta.login(), "senha-segura-123");

        comToken(get("/api/auth/me"), token)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.login").value(conta.login()))
                .andExpect(jsonPath("$.perfil").value("TECNICO"))
                .andExpect(jsonPath("$.senhaHash").doesNotExist());
    }

    @Test
    void trocarSenhaInvalidaTokensAntigos() throws Exception {
        Conta conta = criarUsuario("ATENDENTE");
        String tokenAntigo = Autenticacao.token(mockMvc, objectMapper, conta.login(), "senha-segura-123");

        enviar(patch("/api/auth/senha"), tokenAntigo, Map.of("senhaAtual", "errada", "novaSenha", "nova-senha-456"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value("A senha atual não confere."));
        enviar(patch("/api/auth/senha"), tokenAntigo,
                Map.of("senhaAtual", "senha-segura-123", "novaSenha", "nova-senha-456"))
                .andExpect(status().isNoContent());

        comToken(get("/api/auth/me"), tokenAntigo)
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value("Token inválido ou expirado. Faça login novamente."));
        login(conta.login(), "senha-segura-123").andExpect(status().isUnauthorized());
        String tokenNovo = Autenticacao.token(mockMvc, objectMapper, conta.login(), "nova-senha-456");
        comToken(get("/api/auth/me"), tokenNovo).andExpect(status().isOk());
    }

    @Test
    void usuarioDesativadoPerdeAcessoNaHora() throws Exception {
        Conta conta = criarUsuario("ATENDENTE");
        String token = Autenticacao.token(mockMvc, objectMapper, conta.login(), "senha-segura-123");
        comToken(get("/api/clientes"), token).andExpect(status().isOk());

        comToken(delete("/api/usuarios/{id}", conta.id()), tokenGerente()).andExpect(status().isNoContent());

        comToken(get("/api/clientes"), token).andExpect(status().isUnauthorized());
        login(conta.login(), "senha-segura-123").andExpect(status().isUnauthorized());
        comToken(get("/api/usuarios/{id}", conta.id()), tokenGerente())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativo").value(false));
    }

    @Test
    void mudancaDePerfilValeNoTokenAtual() throws Exception {
        Conta conta = criarUsuario("ATENDENTE");
        String token = Autenticacao.token(mockMvc, objectMapper, conta.login(), "senha-segura-123");
        Map<String, Object> cliente = Map.of("nome", "Cliente", "telefone", "1", "email", conta.login() + "@email.com");
        enviar(post("/api/clientes"), token, cliente).andExpect(status().isCreated());

        enviar(put("/api/usuarios/{id}", conta.id()), tokenGerente(),
                Map.of("nome", "Agora técnico", "perfil", "TECNICO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.perfil").value("TECNICO"));

        enviar(post("/api/clientes"), token, Map.of("nome", "Outro", "telefone", "1", "email", "x" + conta.login() + "@email.com"))
                .andExpect(status().isForbidden());
        enviar(put("/api/ordens-servico/999999"), token, Map.of("laudoTecnico", "Laudo"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cincoErrosBloqueiamEGerenteDesbloqueia() throws Exception {
        Conta conta = criarUsuario("TECNICO");
        for (int tentativa = 1; tentativa < 5; tentativa++) {
            login(conta.login(), "senha-errada")
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.mensagem").value("Login ou senha inválidos."));
        }
        login(conta.login(), "senha-errada")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value(startsWith("Conta bloqueada após 5")));
        login(conta.login(), "senha-segura-123")
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.mensagem").value(startsWith("Conta bloqueada")));
        comToken(get("/api/usuarios/{id}", conta.id()), tokenGerente())
                .andExpect(jsonPath("$.bloqueadoAte", notNullValue()));

        enviar(put("/api/usuarios/{id}", conta.id()), tokenGerente(),
                Map.of("nome", "Técnico", "perfil", "TECNICO"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bloqueadoAte").doesNotExist());
        login(conta.login(), "senha-segura-123").andExpect(status().isOk());
    }

    @Test
    void gerenteNaoDesativaAPropriaConta() throws Exception {
        String token = tokenGerente();
        String eu = comToken(get("/api/auth/me"), token).andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(eu, "$.id");

        comToken(delete("/api/usuarios/{id}", id.longValue()), token)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.mensagem").value(
                        "Você não pode desativar a própria conta nem remover o próprio perfil de gerente."));
    }

    @Test
    void somenteGerenteAcessaUsuariosPorId() throws Exception {
        Conta conta = criarUsuario("ATENDENTE");
        String atendente = Autenticacao.token(mockMvc, objectMapper, conta.login(), "senha-segura-123");

        comToken(get("/api/usuarios/{id}", conta.id()), atendente).andExpect(status().isForbidden());
        comToken(delete("/api/usuarios/{id}", conta.id()), atendente).andExpect(status().isForbidden());
        comToken(get("/api/usuarios/{id}", 999999), tokenGerente()).andExpect(status().isNotFound());
    }
}
