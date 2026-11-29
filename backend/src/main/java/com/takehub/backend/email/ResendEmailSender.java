package com.takehub.backend.email;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ResendEmailSender implements EmailSender {

    private static final Logger log = LoggerFactory.getLogger(ResendEmailSender.class);
    private static final URI API = URI.create("https://api.resend.com/emails");

    private final String apiKey;
    private final String remetente;
    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
    private final JsonMapper json = JsonMapper.builder().build();

    public ResendEmailSender(@Value("${takehub.email.resend-api-key:}") String apiKey,
                             @Value("${takehub.email.remetente}") String remetente) {
        this.apiKey = apiKey;
        this.remetente = remetente;
    }

    @Async
    @Override
    public void enviar(Email email) {
        if (apiKey.isBlank()) {
            log.info("RESEND_API_KEY nao definida; e-mail nao enviado.\nPara: {}\nAssunto: {}\n{}",
                    email.para(), email.assunto(), email.texto());
            return;
        }
        try {
            String corpo = json.writeValueAsString(Map.of(
                    "from", remetente,
                    "to", List.of(email.para()),
                    "subject", email.assunto(),
                    "html", email.html(),
                    "text", email.texto()));
            HttpRequest request = HttpRequest.newBuilder(API)
                    .timeout(Duration.ofSeconds(20))
                    .header("Authorization", "Bearer " + apiKey)
                    .header("Content-Type", "application/json")
                    .header("User-Agent", "takehub-backend")
                    .POST(HttpRequest.BodyPublishers.ofString(corpo))
                    .build();
            HttpResponse<String> response = http.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() / 100 != 2) {
                log.error("Resend recusou o e-mail \"{}\" para {} ({}): {}",
                        email.assunto(), email.para(), response.statusCode(), motivo(response.body()));
                return;
            }
            log.info("E-mail \"{}\" enviado para {}", email.assunto(), email.para());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            log.warn("Envio do e-mail \"{}\" para {} interrompido", email.assunto(), email.para());
        } catch (IOException | RuntimeException e) {
            log.error("Falha ao enviar o e-mail \"{}\" para {}", email.assunto(), email.para(), e);
        }
    }

    private String motivo(String corpo) {
        try {
            JsonNode mensagem = json.readTree(corpo).get("message");
            return mensagem == null ? corpo : mensagem.asString();
        } catch (JacksonException e) {
            return corpo;
        }
    }
}
