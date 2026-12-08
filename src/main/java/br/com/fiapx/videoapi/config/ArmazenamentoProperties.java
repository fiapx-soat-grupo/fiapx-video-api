package br.com.fiapx.videoapi.config;

import java.nio.file.Path;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Pastas locais usadas nesta primeira versao, iguais as do projeto base
 * (uploads, outputs, temp). Nas proximas etapas os arquivos vao para o S3.
 */
@ConfigurationProperties(prefix = "fiapx.armazenamento")
public record ArmazenamentoProperties(Path uploads, Path outputs, Path temp) {
}
