package com.takehub.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.takehub.backend.common.exception.ApiException;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class TokenAcessoServiceTest {

    @Mock
    private TokenAcessoRepository repository;

    private TokenAcessoService service;
    private User usuario;

    @BeforeEach
    void setUp() {
        service = new TokenAcessoService(repository);
        usuario = new User();
        usuario.setId(UUID.randomUUID());
        usuario.setEmail("cliente@example.com");
    }

    @Test
    void storesOnlyTheHashOfTheGeneratedToken() {
        String token = service.gerar(usuario, TokenTipo.REDEFINICAO_SENHA);

        ArgumentCaptor<TokenAcesso> captor = ArgumentCaptor.forClass(TokenAcesso.class);
        verify(repository).save(captor.capture());
        TokenAcesso salvo = captor.getValue();
        assertNotNull(token);
        assertNotEquals(token, salvo.getTokenHash());
        assertEquals(TokenAcessoService.hash(token), salvo.getTokenHash());
        assertTrue(salvo.getExpiraEm().isBefore(LocalDateTime.now().plusHours(1).plusMinutes(1)));
    }

    @Test
    void consumesValidTokenAndMarksItAsUsed() {
        TokenAcesso registro = registro("abc", TokenTipo.CONVITE, LocalDateTime.now().plusDays(1));
        when(repository.findByTokenHash(TokenAcessoService.hash("abc"))).thenReturn(Optional.of(registro));
        when(repository.findByUsuarioAndTipoAndUsadoEmIsNull(usuario, TokenTipo.CONVITE)).thenReturn(List.of(registro));

        User resultado = service.consumir("abc", TokenTipo.CONVITE);

        assertEquals(usuario, resultado);
        assertNotNull(registro.getUsadoEm());
    }

    @Test
    void rejectsExpiredToken() {
        TokenAcesso registro = registro("abc", TokenTipo.REDEFINICAO_SENHA, LocalDateTime.now().minusMinutes(1));
        when(repository.findByTokenHash(TokenAcessoService.hash("abc"))).thenReturn(Optional.of(registro));

        ApiException ex = assertThrows(ApiException.class,
                () -> service.consumir("abc", TokenTipo.REDEFINICAO_SENHA));

        assertEquals(400, ex.getStatus().value());
        verify(repository, never()).save(any());
    }

    @Test
    void rejectsTokenOfAnotherType() {
        TokenAcesso registro = registro("abc", TokenTipo.CONVITE, LocalDateTime.now().plusDays(1));
        when(repository.findByTokenHash(TokenAcessoService.hash("abc"))).thenReturn(Optional.of(registro));

        assertThrows(ApiException.class, () -> service.consumir("abc", TokenTipo.REDEFINICAO_SENHA));
    }

    @Test
    void rejectsAlreadyUsedToken() {
        TokenAcesso registro = registro("abc", TokenTipo.CONVITE, LocalDateTime.now().plusDays(1));
        registro.setUsadoEm(LocalDateTime.now().minusMinutes(5));
        when(repository.findByTokenHash(TokenAcessoService.hash("abc"))).thenReturn(Optional.of(registro));

        assertThrows(ApiException.class, () -> service.consumir("abc", TokenTipo.CONVITE));
    }

    private TokenAcesso registro(String token, TokenTipo tipo, LocalDateTime expiraEm) {
        TokenAcesso registro = new TokenAcesso();
        registro.setUsuario(usuario);
        registro.setTipo(tipo);
        registro.setTokenHash(TokenAcessoService.hash(token));
        registro.setExpiraEm(expiraEm);
        return registro;
    }
}
