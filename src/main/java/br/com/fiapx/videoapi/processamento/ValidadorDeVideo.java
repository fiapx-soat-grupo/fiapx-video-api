package br.com.fiapx.videoapi.processamento;

import java.util.Locale;
import java.util.Set;

/** Aceita as mesmas extensoes do projeto base. */
public final class ValidadorDeVideo {

    public static final Set<String> EXTENSOES = Set.of(".mp4", ".avi", ".mov", ".mkv", ".wmv", ".flv", ".webm");

    private ValidadorDeVideo() {
    }

    public static boolean extensaoValida(String nomeArquivo) {
        if (nomeArquivo == null) {
            return false;
        }
        int ponto = nomeArquivo.lastIndexOf('.');
        return ponto >= 0 && EXTENSOES.contains(nomeArquivo.substring(ponto).toLowerCase(Locale.ROOT));
    }
}
