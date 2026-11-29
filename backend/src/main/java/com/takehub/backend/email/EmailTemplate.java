package com.takehub.backend.email;

import java.util.ArrayList;
import java.util.List;
import org.springframework.web.util.HtmlUtils;

public final class EmailTemplate {

    private static final String COR_PRIMARIA = "#7c3aed";

    private final String titulo;
    private final List<String> paragrafos = new ArrayList<>();
    private String citacaoAutor;
    private String citacao;
    private String botaoTexto;
    private String botaoUrl;
    private String rodape;

    private EmailTemplate(String titulo) {
        this.titulo = titulo;
    }

    public static EmailTemplate titulo(String titulo) {
        return new EmailTemplate(titulo);
    }

    public EmailTemplate saudacao(String nome) {
        return paragrafo("Olá, " + nome + "!");
    }

    public EmailTemplate paragrafo(String texto) {
        paragrafos.add(texto);
        return this;
    }

    public EmailTemplate citacao(String autor, String texto) {
        if (texto != null && !texto.isBlank()) {
            this.citacaoAutor = autor;
            this.citacao = texto.trim();
        }
        return this;
    }

    public EmailTemplate botao(String texto, String url) {
        this.botaoTexto = texto;
        this.botaoUrl = url;
        return this;
    }

    public EmailTemplate rodape(String texto) {
        this.rodape = texto;
        return this;
    }

    public Email para(String destinatario, String assunto) {
        return new Email(destinatario, assunto, html(), texto());
    }

    private String html() {
        StringBuilder corpo = new StringBuilder();
        corpo.append("<h1 style=\"margin:0 0 16px;font-size:22px;color:#111827;\">")
                .append(esc(titulo)).append("</h1>");
        for (String paragrafo : paragrafos) {
            corpo.append("<p style=\"margin:0 0 14px;font-size:15px;line-height:1.6;color:#374151;\">")
                    .append(esc(paragrafo)).append("</p>");
        }
        if (citacao != null) {
            corpo.append("<div style=\"margin:20px 0;padding:14px 16px;background:#f5f3ff;border-left:4px solid ")
                    .append(COR_PRIMARIA).append(";border-radius:6px;\">");
            if (citacaoAutor != null) {
                corpo.append("<p style=\"margin:0 0 6px;font-size:13px;font-weight:600;color:#6d28d9;\">")
                        .append(esc(citacaoAutor)).append("</p>");
            }
            corpo.append("<p style=\"margin:0;font-size:15px;line-height:1.6;color:#374151;\">")
                    .append(esc(citacao).replace("\n", "<br>")).append("</p></div>");
        }
        if (botaoUrl != null) {
            corpo.append("<table role=\"presentation\" cellspacing=\"0\" cellpadding=\"0\" style=\"margin:24px 0;\"><tr>")
                    .append("<td style=\"border-radius:10px;background:").append(COR_PRIMARIA).append(";\">")
                    .append("<a href=\"").append(esc(botaoUrl)).append("\" style=\"display:inline-block;")
                    .append("padding:13px 26px;font-size:15px;font-weight:600;color:#ffffff;text-decoration:none;\">")
                    .append(esc(botaoTexto)).append("</a></td></tr></table>")
                    .append("<p style=\"margin:0 0 14px;font-size:13px;line-height:1.5;color:#6b7280;\">")
                    .append("Se o botão não funcionar, copie e cole este endereço no navegador:<br>")
                    .append("<a href=\"").append(esc(botaoUrl)).append("\" style=\"color:").append(COR_PRIMARIA)
                    .append(";word-break:break-all;\">").append(esc(botaoUrl)).append("</a></p>");
        }
        if (rodape != null) {
            corpo.append("<p style=\"margin:20px 0 0;font-size:13px;line-height:1.5;color:#9ca3af;\">")
                    .append(esc(rodape)).append("</p>");
        }

        return "<!doctype html><html lang=\"pt-BR\"><head><meta charset=\"utf-8\">"
                + "<meta name=\"viewport\" content=\"width=device-width,initial-scale=1\"><title>" + esc(titulo)
                + "</title></head><body style=\"margin:0;padding:0;background:#f3f4f6;"
                + "font-family:Inter,Segoe UI,Helvetica,Arial,sans-serif;\">"
                + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" "
                + "style=\"background:#f3f4f6;padding:32px 16px;\"><tr><td align=\"center\">"
                + "<table role=\"presentation\" width=\"100%\" cellspacing=\"0\" cellpadding=\"0\" "
                + "style=\"max-width:560px;\"><tr><td style=\"padding:0 0 16px;font-size:20px;font-weight:700;"
                + "color:" + COR_PRIMARIA + ";\">&#9654; TakeHub</td></tr>"
                + "<tr><td style=\"background:#ffffff;border-radius:14px;padding:32px 28px;\">" + corpo
                + "</td></tr><tr><td style=\"padding:16px 0 0;font-size:12px;color:#9ca3af;text-align:center;\">"
                + "TakeHub · Gestão de Edição</td></tr></table></td></tr></table></body></html>";
    }

    private String texto() {
        StringBuilder texto = new StringBuilder(titulo).append("\n\n");
        paragrafos.forEach(p -> texto.append(p).append("\n\n"));
        if (citacao != null) {
            if (citacaoAutor != null) {
                texto.append(citacaoAutor).append(":\n");
            }
            texto.append("\"").append(citacao).append("\"\n\n");
        }
        if (botaoUrl != null) {
            texto.append(botaoTexto).append(": ").append(botaoUrl).append("\n\n");
        }
        if (rodape != null) {
            texto.append(rodape).append("\n");
        }
        return texto.toString().trim();
    }

    private static String esc(String valor) {
        return valor == null ? "" : HtmlUtils.htmlEscape(valor, "UTF-8");
    }
}
