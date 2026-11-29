package com.takehub.backend.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DefinirSenhaRequest(
        @NotBlank String token,
        @NotBlank @Size(min = 6, max = 12, message = "A senha deve ter entre 6 e 12 caracteres") String senha
) {
}
