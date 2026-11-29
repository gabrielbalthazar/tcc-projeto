package com.takehub.backend.auth;

import com.takehub.backend.common.exception.ApiException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TokenAcessoService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final TokenAcessoRepository repository;

    public TokenAcessoService(TokenAcessoRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public String gerar(User usuario, TokenTipo tipo) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        TokenAcesso registro = new TokenAcesso();
        registro.setUsuario(usuario);
        registro.setTipo(tipo);
        registro.setTokenHash(hash(token));
        registro.setExpiraEm(LocalDateTime.now().plus(tipo.validade()));
        repository.save(registro);
        return token;
    }

    public boolean emitidoRecentemente(User usuario, TokenTipo tipo, Duration intervalo) {
        return repository.existsByUsuarioAndTipoAndCriadoEmAfter(usuario, tipo, LocalDateTime.now().minus(intervalo));
    }

    @Transactional
    public User consumir(String token, TokenTipo tipo) {
        LocalDateTime agora = LocalDateTime.now();
        TokenAcesso registro = repository.findByTokenHash(hash(token == null ? "" : token.trim()))
                .filter(t -> t.getTipo() == tipo)
                .filter(t -> t.isValido(agora))
                .orElseThrow(() -> new ApiException(
                        HttpStatus.BAD_REQUEST, "Este link é inválido ou expirou. Solicite um novo."));

        User usuario = registro.getUsuario();
        List<TokenAcesso> pendentes = repository.findByUsuarioAndTipoAndUsadoEmIsNull(usuario, tipo);
        pendentes.forEach(t -> t.setUsadoEm(agora));
        registro.setUsadoEm(agora);
        repository.saveAll(pendentes);
        repository.save(registro);
        return usuario;
    }

    static String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
