package com.takehub.backend.auth;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TokenAcessoRepository extends JpaRepository<TokenAcesso, UUID> {

    Optional<TokenAcesso> findByTokenHash(String tokenHash);

    List<TokenAcesso> findByUsuarioAndTipoAndUsadoEmIsNull(User usuario, TokenTipo tipo);

    boolean existsByUsuarioAndTipoAndCriadoEmAfter(User usuario, TokenTipo tipo, LocalDateTime limite);
}
