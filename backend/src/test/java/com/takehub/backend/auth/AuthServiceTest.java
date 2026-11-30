package com.takehub.backend.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.takehub.backend.auth.dto.AuthResponse;
import com.takehub.backend.auth.dto.DefinirSenhaRequest;
import com.takehub.backend.auth.dto.EsqueciSenhaRequest;
import com.takehub.backend.common.exception.ApiException;
import com.takehub.backend.email.NotificacaoService;
import com.takehub.backend.security.JwtService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock
    private UserRepository userRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @Mock
    private TokenAcessoService tokenService;

    @Mock
    private NotificacaoService notificacaoService;

    private AuthService service;

    @BeforeEach
    void setUp() {
        JwtService jwtService = new JwtService("segredo-de-teste-com-pelo-menos-32-bytes-0123456789", 60, 30);
        service = new AuthService(userRepository, passwordEncoder, jwtService, tokenService, notificacaoService);
    }

    @Test
    void forgotPasswordIgnoresUnknownEmail() {
        when(userRepository.findByEmailIgnoreCase("ninguem@example.com")).thenReturn(Optional.empty());

        service.esqueciSenha(new EsqueciSenhaRequest("ninguem@example.com"));

        verifyNoInteractions(notificacaoService);
    }

    @Test
    void forgotPasswordSendsResetLinkToActiveAccount() {
        User usuario = user(false);
        when(userRepository.findByEmailIgnoreCase(usuario.getEmail())).thenReturn(Optional.of(usuario));

        service.esqueciSenha(new EsqueciSenhaRequest(usuario.getEmail()));

        verify(notificacaoService).redefinicaoSenha(usuario);
    }

    @Test
    void forgotPasswordSendsInviteToPendingAccount() {
        User usuario = user(true);
        when(userRepository.findByEmailIgnoreCase(usuario.getEmail())).thenReturn(Optional.of(usuario));

        service.esqueciSenha(new EsqueciSenhaRequest(usuario.getEmail()));

        verify(notificacaoService).conviteCliente(usuario, null);
        verify(notificacaoService, never()).redefinicaoSenha(any());
    }

    @Test
    void forgotPasswordDoesNotResendWithinInterval() {
        User usuario = user(false);
        when(userRepository.findByEmailIgnoreCase(usuario.getEmail())).thenReturn(Optional.of(usuario));
        when(tokenService.emitidoRecentemente(any(), any(), any())).thenReturn(true);

        service.esqueciSenha(new EsqueciSenhaRequest(usuario.getEmail()));

        verifyNoInteractions(notificacaoService);
    }

    @Test
    void resetPasswordStoresNewHashAndLogsIn() {
        User usuario = user(false);
        when(tokenService.consumir("tok", TokenTipo.REDEFINICAO_SENHA)).thenReturn(usuario);
        when(passwordEncoder.encode("nova123")).thenReturn("novo-hash");

        AuthResponse response = service.redefinirSenha(new DefinirSenhaRequest("tok", "nova123"));

        assertEquals("novo-hash", usuario.getSenhaHash());
        assertNotNull(response.token());
        verify(userRepository).save(usuario);
    }

    @Test
    void activatesPendingAccountFromInvite() {
        User usuario = user(true);
        when(tokenService.consumir("tok", TokenTipo.CONVITE)).thenReturn(usuario);
        when(passwordEncoder.encode("senha1")).thenReturn("hash");

        service.ativarConta(new DefinirSenhaRequest("tok", "senha1"));

        assertEquals("hash", usuario.getSenhaHash());
    }

    @Test
    void inviteCannotOverwriteActiveAccount() {
        User usuario = user(false);
        when(tokenService.consumir("tok", TokenTipo.CONVITE)).thenReturn(usuario);

        ApiException ex = assertThrows(ApiException.class,
                () -> service.ativarConta(new DefinirSenhaRequest("tok", "senha1")));

        assertEquals(409, ex.getStatus().value());
        assertEquals("hash-antigo", usuario.getSenhaHash());
    }

    private static User user(boolean pendente) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setNome("Cliente");
        user.setEmail("cliente@example.com");
        user.setTipo(UserRole.CLIENTE);
        if (!pendente) {
            user.setSenhaHash("hash-antigo");
        }
        return user;
    }
}
