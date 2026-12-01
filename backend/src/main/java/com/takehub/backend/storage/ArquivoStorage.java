package com.takehub.backend.storage;

import org.springframework.web.multipart.MultipartFile;

public interface ArquivoStorage {

    ArquivoArmazenado enviar(MultipartFile arquivo, String pasta);

    void remover(String publicId);

    record ArquivoArmazenado(String url, String publicId, long bytes) { }
}
