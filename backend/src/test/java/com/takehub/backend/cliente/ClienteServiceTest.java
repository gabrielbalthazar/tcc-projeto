package com.takehub.backend.cliente;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.takehub.backend.auth.TokenAcessoService;
import com.takehub.backend.auth.TokenTipo;
import com.takehub.backend.auth.User;
import com.takehub.backend.auth.UserRepository;
import com.takehub.backend.auth.UserRole;
import com.takehub.backend.cliente.dto.ClienteRequest;
import com.takehub.backend.common.exception.ApiException;
import com.takehub.backend.email.NotificacaoService;
import com.takehub.backend.projeto.ProjetoRepository;
import com.takehub.backend.projeto.ProjetoStatus;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class ClienteServiceTest {

    @Mock
    private ClienteRepository clienteRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private ProjetoRepository projetoRepository;

    @Mock
    private NotificacaoService notificacaoService;

    @Mock
    private TokenAcessoService tokenService;

    private ClienteService service;
    private User editor;
    private ClienteRequest request;

    @BeforeEach
    void setUp() {
        service = new ClienteService(clienteRepository, userRepository, projetoRepository, notificacaoService, tokenService);
        editor = user("editor@example.com", UserRole.EDITOR, false);
        request = new ClienteRequest("Cliente Teste", "Empresa", "cliente@example.com", "", "");
    }

    @Test
    void rejectsEmailAlreadyOwnedByEditor() {
        User editorAccount = user(request.email(), UserRole.EDITOR, false);
        when(userRepository.findByEmailIgnoreCase(request.email())).thenReturn(Optional.of(editorAccount));

        ApiException exception = assertThrows(ApiException.class, () -> service.criar(request, editor));

        assertEquals(409, exception.getStatus().value());
        verify(clienteRepository, never()).save(any());
    }

    @Test
    void returnsExistingClientWhenAlreadyInEditorsPortfolio() {
        User client = user(request.email(), UserRole.CLIENTE, true);
        Cliente existing = new Cliente();
        existing.setId(UUID.randomUUID());
        existing.setEditor(editor);
        existing.setUsuario(client);
        existing.setNome("Cliente existente");
        when(userRepository.findByEmailIgnoreCase(request.email())).thenReturn(Optional.of(client));
        when(clienteRepository.existsByEditorAndUsuario(editor, client)).thenReturn(true);
        when(clienteRepository.findByEditorAndUsuario(editor, client)).thenReturn(Optional.of(existing));
        when(projetoRepository.countByClienteAndEditorAndStatusNotIn(client, editor,
                List.of(ProjetoStatus.APROVADO, ProjetoStatus.CANCELADO))).thenReturn(0L);

        var response = service.criar(request, editor);

        assertEquals(existing.getId().toString(), response.id());
        verify(clienteRepository, never()).save(any());
        verifyNoInteractions(notificacaoService);
    }

    @Test
    void createsAssociationForExistingClientAccount() {
        User client = user(request.email(), UserRole.CLIENTE, true);
        when(userRepository.findByEmailIgnoreCase(request.email())).thenReturn(Optional.of(client));
        when(clienteRepository.existsByEditorAndUsuario(editor, client)).thenReturn(false);
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(invocation -> {
            Cliente saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        when(projetoRepository.countByClienteAndEditorAndStatusNotIn(client, editor,
                List.of(ProjetoStatus.APROVADO, ProjetoStatus.CANCELADO))).thenReturn(0L);

        var response = service.criar(request, editor);

        assertEquals(request.email(), response.email());
        assertEquals("Cliente Teste", response.nome());
        verify(clienteRepository).save(any(Cliente.class));
        verify(notificacaoService).conviteCliente(client, editor);
    }

    @Test
    void sendsInviteWhenCreatingNewClientAccount() {
        when(userRepository.findByEmailIgnoreCase(request.email())).thenReturn(Optional.empty());
        when(userRepository.save(any(User.class))).thenAnswer(invocation -> {
            User saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(invocation -> {
            Cliente saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        service.criar(request, editor);

        verify(notificacaoService).conviteCliente(argThat(u -> u.getEmail().equals(request.email())), eq(editor));
        verify(notificacaoService, never()).clienteAdicionado(any(), any());
    }

    @Test
    void notifiesActiveClientAddedToPortfolio() {
        User client = user(request.email(), UserRole.CLIENTE, false);
        when(userRepository.findByEmailIgnoreCase(request.email())).thenReturn(Optional.of(client));
        when(clienteRepository.existsByEditorAndUsuario(editor, client)).thenReturn(false);
        when(clienteRepository.save(any(Cliente.class))).thenAnswer(invocation -> {
            Cliente saved = invocation.getArgument(0);
            saved.setId(UUID.randomUUID());
            return saved;
        });

        service.criar(request, editor);

        verify(notificacaoService).clienteAdicionado(client, editor);
        verify(notificacaoService, never()).conviteCliente(any(), any());
    }

    @Test
    void resendsInviteToPendingClient() {
        Cliente cliente = clienteDoEditor(user(request.email(), UserRole.CLIENTE, true));
        when(clienteRepository.findByIdAndEditor(cliente.getId(), editor)).thenReturn(Optional.of(cliente));

        service.reenviarConvite(cliente.getId(), editor);

        verify(notificacaoService).conviteCliente(cliente.getUsuario(), editor);
    }

    @Test
    void doesNotResendInviteToActiveClient() {
        Cliente cliente = clienteDoEditor(user(request.email(), UserRole.CLIENTE, false));
        when(clienteRepository.findByIdAndEditor(cliente.getId(), editor)).thenReturn(Optional.of(cliente));

        ApiException ex = assertThrows(ApiException.class, () -> service.reenviarConvite(cliente.getId(), editor));

        assertEquals(409, ex.getStatus().value());
        verifyNoInteractions(notificacaoService);
    }

    @Test
    void throttlesInviteResend() {
        Cliente cliente = clienteDoEditor(user(request.email(), UserRole.CLIENTE, true));
        when(clienteRepository.findByIdAndEditor(cliente.getId(), editor)).thenReturn(Optional.of(cliente));
        when(tokenService.emitidoRecentemente(eq(cliente.getUsuario()), eq(TokenTipo.CONVITE), any()))
                .thenReturn(true);

        ApiException ex = assertThrows(ApiException.class, () -> service.reenviarConvite(cliente.getId(), editor));

        assertEquals(429, ex.getStatus().value());
        verifyNoInteractions(notificacaoService);
    }

    private Cliente clienteDoEditor(User usuario) {
        Cliente cliente = new Cliente();
        cliente.setId(UUID.randomUUID());
        cliente.setEditor(editor);
        cliente.setUsuario(usuario);
        cliente.setNome(usuario.getNome());
        return cliente;
    }

    private static User user(String email, UserRole role, boolean pending) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setEmail(email);
        user.setTipo(role);
        user.setNome("Teste");
        if (!pending) {
            user.setSenhaHash("hash");
        }
        return user;
    }
}
