package com.takehub.backend.auth;

import java.time.Duration;

public enum TokenTipo {
    REDEFINICAO_SENHA(Duration.ofHours(1)),
    CONVITE(Duration.ofDays(7));

    private final Duration validade;

    TokenTipo(Duration validade) {
        this.validade = validade;
    }

    public Duration validade() {
        return validade;
    }
}
