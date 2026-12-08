package br.com.fiapx.videoapi.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Parametros do ffmpeg: caminho do executavel e quantos frames por segundo extrair. */
@ConfigurationProperties(prefix = "fiapx.processamento")
public record ProcessamentoProperties(String ffmpeg, int framesPorSegundo) {
}
