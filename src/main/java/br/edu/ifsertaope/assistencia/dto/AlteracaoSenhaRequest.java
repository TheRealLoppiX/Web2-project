package br.edu.ifsertaope.assistencia.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AlteracaoSenhaRequest(

        @Schema(example = "senha-atual-123")
        @NotBlank(message = "O campo senhaAtual é obrigatório.")
        String senhaAtual,

        @Schema(example = "nova-senha-456")
        @NotBlank(message = "O campo novaSenha é obrigatório.")
        @Size(min = 8, max = 72, message = "O campo novaSenha deve ter entre 8 e 72 caracteres.")
        String novaSenha) {
}
