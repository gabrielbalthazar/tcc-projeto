package com.takehub.backend.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import com.takehub.backend.projeto.ProjetoService;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;


@Component
public class SchemaAjustes implements ApplicationRunner {

    private final JdbcTemplate jdbcTemplate;
    private final ProjetoService projetoService;

    public SchemaAjustes(JdbcTemplate jdbcTemplate, ProjetoService projetoService) {
        this.jdbcTemplate = jdbcTemplate;
        this.projetoService = projetoService;
    }

    @Override
    public void run(ApplicationArguments args) {
        jdbcTemplate.execute("ALTER TABLE users ALTER COLUMN senha_hash DROP NOT NULL");
        jdbcTemplate.execute("ALTER TABLE versoes DROP COLUMN IF EXISTS caminho_arquivo");
        jdbcTemplate.execute("ALTER TABLE projetos DROP CONSTRAINT IF EXISTS projetos_status_check");
        projetoService.recalcularProgressoDeTodos();
    }
}
