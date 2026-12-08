package br.com.fiapx.videoapi.dto;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Resposta do upload. Os nomes dos campos sao os mesmos do projeto base,
 * para a pagina HTML original continuar funcionando sem mudanca.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ResultadoProcessamento(
        boolean success,
        String message,
        @JsonProperty("zip_path") String zipPath,
        @JsonProperty("frame_count") Integer frameCount,
        List<String> images) {

    public static ResultadoProcessamento sucesso(String zip, List<String> imagens) {
        return new ResultadoProcessamento(true,
                "Processamento concluído! " + imagens.size() + " frames extraídos.",
                zip, imagens.size(), imagens);
    }

    public static ResultadoProcessamento erro(String mensagem) {
        return new ResultadoProcessamento(false, mensagem, null, null, null);
    }
}
