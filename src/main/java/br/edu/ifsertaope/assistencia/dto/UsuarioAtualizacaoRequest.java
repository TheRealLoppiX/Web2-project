package br.edu.ifsertaope.assistencia.dto;

import br.edu.ifsertaope.assistencia.model.Perfil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Schema(description = "Atualizar um usuário também zera as tentativas de login e remove o bloqueio")
public record UsuarioAtualizacaoRequest(

        @Schema(example = "Carla Souza")
        @NotBlank(message = "O campo nome é obrigatório.")
        @Size(max = 120, message = "O campo nome deve ter no máximo 120 caracteres.")
        String nome,

        @Schema(example = "TECNICO")
        @NotNull(message = "O campo perfil é obrigatório.")
        Perfil perfil,

        @Schema(example = "true", description = "Quando informado, reativa ou desativa o usuário")
        Boolean ativo) {
}
