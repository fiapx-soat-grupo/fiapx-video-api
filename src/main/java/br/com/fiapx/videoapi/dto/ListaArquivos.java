package br.com.fiapx.videoapi.dto;

import java.util.List;

/** Resposta do {@code GET /api/status}. */
public record ListaArquivos(List<ArquivoZip> files, int total) {

    public static ListaArquivos de(List<ArquivoZip> arquivos) {
        return new ListaArquivos(arquivos, arquivos.size());
    }
}
