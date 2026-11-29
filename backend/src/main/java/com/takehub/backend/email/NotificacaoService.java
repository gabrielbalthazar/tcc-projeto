package com.takehub.backend.email;

import com.takehub.backend.auth.TokenAcessoService;
import com.takehub.backend.auth.TokenTipo;
import com.takehub.backend.auth.User;
import com.takehub.backend.common.transacao.Transacoes;
import com.takehub.backend.projeto.Projeto;
import com.takehub.backend.versao.Versao;
import com.takehub.backend.versao.VersaoStatus;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

@Service
public class NotificacaoService {

    private final EmailSender emailSender;
    private final TokenAcessoService tokenService;
    private final String frontendUrl;

    public NotificacaoService(EmailSender emailSender,
                              TokenAcessoService tokenService,
                              @Value("${takehub.frontend-url}") String frontendUrl) {
        this.emailSender = emailSender;
        this.tokenService = tokenService;
        this.frontendUrl = StringUtils.trimTrailingCharacter(frontendUrl.trim(), '/');
    }

    public void conviteCliente(User cliente, User editor) {
        String link = linkConvite(cliente);
        EmailTemplate template = EmailTemplate.titulo("Você foi convidado para o TakeHub")
                .saudacao(cliente.getNome());
        if (editor != null) {
            template.paragrafo(editor.getNome() + " cadastrou você como cliente no TakeHub, a plataforma "
                    + "onde vocês vão acompanhar os projetos, assistir às versões dos vídeos e enviar feedbacks.");
        } else {
            template.paragrafo("Você tem um cadastro de cliente no TakeHub aguardando ativação. Nele você "
                    + "acompanha os projetos, assiste às versões dos vídeos e envia feedbacks.");
        }
        template.paragrafo("Para começar, crie sua senha de acesso pelo botão abaixo.")
                .botao("Criar minha conta", link)
                .rodape("O link é válido por 7 dias. Se você não esperava este convite, ignore este e-mail.");
        enviar(template.para(cliente.getEmail(),
                editor != null ? editor.getNome() + " convidou você para o TakeHub" : "Ative sua conta no TakeHub"));
    }

    public void clienteAdicionado(User cliente, User editor) {
        enviar(EmailTemplate.titulo("Você tem um novo editor no TakeHub")
                .saudacao(cliente.getNome())
                .paragrafo(editor.getNome() + " adicionou você à lista de clientes no TakeHub. Os projetos "
                        + "compartilhados com você vão aparecer no seu portal.")
                .botao("Acessar o TakeHub", frontendUrl + "/auth")
                .para(cliente.getEmail(), editor.getNome() + " adicionou você no TakeHub"));
    }

    public void redefinicaoSenha(User usuario) {
        String token = tokenService.gerar(usuario, TokenTipo.REDEFINICAO_SENHA);
        enviar(EmailTemplate.titulo("Redefinição de senha")
                .saudacao(usuario.getNome())
                .paragrafo("Recebemos um pedido para redefinir a senha da sua conta no TakeHub. "
                        + "Clique no botão abaixo para escolher uma nova senha.")
                .botao("Redefinir senha", frontendUrl + "/auth/redefinir-senha?token=" + token)
                .rodape("O link é válido por 1 hora e só pode ser usado uma vez. Se você não pediu a "
                        + "redefinição, ignore este e-mail: sua senha continua a mesma.")
                .para(usuario.getEmail(), "Redefina sua senha do TakeHub"));
    }

    public void novaVersao(Versao versao) {
        Projeto projeto = versao.getProjeto();
        User cliente = projeto.getCliente();
        User editor = projeto.getEditor();
        String rotulo = "v" + versao.getNumero();

        EmailTemplate template = EmailTemplate.titulo("Nova versão para revisão")
                .saudacao(cliente.getNome())
                .paragrafo(editor.getNome() + " enviou a versão " + rotulo + " do projeto \"" + projeto.getNome()
                        + "\". Assista ao vídeo e diga se está aprovado ou se precisa de ajustes.")
                .citacao("Mensagem de " + editor.getNome(), versao.getMensagemEditor());
        if (cliente.isCadastroPendente()) {
            template.paragrafo("Você ainda não ativou sua conta. Crie sua senha para assistir ao vídeo.")
                    .botao("Criar conta e assistir", linkConvite(cliente));
        } else {
            template.botao("Assistir e avaliar", frontendUrl + "/portal/projetos/" + projeto.getId());
        }
        enviar(template.para(cliente.getEmail(), "Nova versão de \"" + projeto.getNome() + "\" (" + rotulo + ")"));
    }

    public void versaoAvaliada(Versao versao) {
        Projeto projeto = versao.getProjeto();
        User cliente = projeto.getCliente();
        User editor = projeto.getEditor();
        String rotulo = "v" + versao.getNumero();
        boolean aprovada = versao.getStatus() == VersaoStatus.APROVADA;

        EmailTemplate template = EmailTemplate.titulo(aprovada ? "Versão aprovada!" : "Ajustes solicitados")
                .saudacao(editor.getNome())
                .paragrafo(aprovada
                        ? cliente.getNome() + " aprovou a versão " + rotulo + " do projeto \"" + projeto.getNome()
                                + "\". O projeto foi concluído."
                        : cliente.getNome() + " pediu ajustes na versão " + rotulo + " do projeto \""
                                + projeto.getNome() + "\".")
                .citacao("Comentário de " + cliente.getNome(), versao.getComentarioCliente())
                .botao("Ver projeto", frontendUrl + "/projetos");
        String assunto = aprovada
                ? "\"" + projeto.getNome() + "\" foi aprovado (" + rotulo + ")"
                : "Ajustes solicitados em \"" + projeto.getNome() + "\" (" + rotulo + ")";
        enviar(template.para(editor.getEmail(), assunto));
    }

    private String linkConvite(User cliente) {
        return frontendUrl + "/auth/convite?token=" + tokenService.gerar(cliente, TokenTipo.CONVITE);
    }

    private void enviar(Email email) {
        Transacoes.aposCommit(() -> emailSender.enviar(email));
    }
}
