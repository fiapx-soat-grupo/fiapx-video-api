package br.com.fiapx.videoapi.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Um zip disponivel para download, como no {@code /api/status} do projeto base. */
public record ArquivoZip(
        String filename,
        long size,
        @JsonProperty("created_at") String createdAt,
        @JsonProperty("download_url") String downloadUrl) {
}
