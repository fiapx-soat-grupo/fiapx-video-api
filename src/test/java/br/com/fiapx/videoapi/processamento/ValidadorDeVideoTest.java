package br.com.fiapx.videoapi.processamento;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

class ValidadorDeVideoTest {

    @ParameterizedTest
    @ValueSource(strings = {"video.mp4", "VIDEO.MP4", "aula.mov", "a.b.mkv", "clip.webm"})
    void aceitaExtensoesDeVideo(String nome) {
        assertThat(ValidadorDeVideo.extensaoValida(nome)).isTrue();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"foto.png", "documento.pdf", "semextensao", "video.mp4.exe"})
    void recusaOutrosArquivos(String nome) {
        assertThat(ValidadorDeVideo.extensaoValida(nome)).isFalse();
    }
}
