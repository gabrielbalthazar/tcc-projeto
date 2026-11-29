package com.takehub.backend.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.takehub.backend.auth.TokenAcessoService;
import com.takehub.backend.auth.TokenTipo;
import com.takehub.backend.auth.User;
import com.takehub.backend.auth.UserRole;
import com.takehub.backend.projeto.Projeto;
import com.takehub.backend.versao.Versao;
import com.takehub.backend.versao.VersaoStatus;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NotificacaoServiceTest {

    @Mock
    private EmailSender emailSender;

    @Mock
    private TokenAcessoService tokenService;

    private NotificacaoService service;
    private User editor;
    private User cliente;
    private Projeto projeto;

    @BeforeEach
    void setUp() {
        service = new NotificacaoService(emailSender, tokenService, "http://localhost:4200/");
        editor = user("Ana Editora", "editor@example.com", UserRole.EDITOR, false);
        cliente = user("Carlos Cliente", "cliente@example.com", UserRole.CLIENTE, false);
        projeto = new Projeto();
        projeto.setId(UUID.randomUUID());
        projeto.setNome("Vídeo institucional");
        projeto.setEditor(editor);
        projeto.setCliente(cliente);
    }

    @Test
    void inviteContainsEditorNameAndActivationLink() {
        User pendente = user("Carlos Cliente", "cliente@example.com", UserRole.CLIENTE, true);
        when(tokenService.gerar(pendente, TokenTipo.CONVITE)).thenReturn("tok123");

        service.conviteCliente(pendente, editor);

        Email email = enviado();
        assertEquals("cliente@example.com", email.para());
        assertTrue(email.assunto().contains("Ana Editora"));
        assertTrue(email.html().contains("http://localhost:4200/auth/convite?token=tok123"));
        assertTrue(email.texto().contains("Ana Editora cadastrou você"));
    }

    @Test
    void newVersionLinksActiveClientToProjectPage() {
        Versao versao = versao(2, VersaoStatus.AGUARDANDO_REVISAO);
        versao.setMensagemEditor("Ajustei a <trilha>");

        service.novaVersao(versao);

        Email email = enviado();
        assertEquals("cliente@example.com", email.para());
        assertTrue(email.assunto().contains("v2"));
        assertTrue(email.html().contains("/portal/projetos/" + projeto.getId()));
        assertTrue(email.html().contains("Ajustei a &lt;trilha&gt;"));
        assertFalse(email.html().contains("<trilha>"));
        verifyNoInteractions(tokenService);
    }

    @Test
    void newVersionInvitesPendingClient() {
        User pendente = user("Carlos Cliente", "cliente@example.com", UserRole.CLIENTE, true);
        projeto.setCliente(pendente);
        when(tokenService.gerar(pendente, TokenTipo.CONVITE)).thenReturn("tok456");

        service.novaVersao(versao(1, VersaoStatus.AGUARDANDO_REVISAO));

        assertTrue(enviado().html().contains("/auth/convite?token=tok456"));
    }

    @Test
    void adjustmentRequestNotifiesEditorWithComment() {
        Versao versao = versao(1, VersaoStatus.AJUSTES_SOLICITADOS);
        versao.setComentarioCliente("Encurtar a abertura");

        service.versaoAvaliada(versao);

        Email email = enviado();
        assertEquals("editor@example.com", email.para());
        assertTrue(email.assunto().startsWith("Ajustes solicitados"));
        assertTrue(email.html().contains("Encurtar a abertura"));
    }

    @Test
    void approvalNotifiesEditor() {
        service.versaoAvaliada(versao(3, VersaoStatus.APROVADA));

        Email email = enviado();
        assertEquals("editor@example.com", email.para());
        assertTrue(email.assunto().contains("aprovado"));
    }

    private Email enviado() {
        ArgumentCaptor<Email> captor = ArgumentCaptor.forClass(Email.class);
        verify(emailSender).enviar(captor.capture());
        return captor.getValue();
    }

    private Versao versao(int numero, VersaoStatus status) {
        Versao versao = new Versao();
        versao.setId(UUID.randomUUID());
        versao.setProjeto(projeto);
        versao.setNumero(numero);
        versao.setStatus(status);
        return versao;
    }

    private static User user(String nome, String email, UserRole tipo, boolean pendente) {
        User user = new User();
        user.setId(UUID.randomUUID());
        user.setNome(nome);
        user.setEmail(email);
        user.setTipo(tipo);
        if (!pendente) {
            user.setSenhaHash("hash");
        }
        return user;
    }
}
