package br.com.fiapx.videoapi.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import br.com.fiapx.videoapi.config.ArmazenamentoProperties;
import br.com.fiapx.videoapi.dto.ArquivoZip;
import br.com.fiapx.videoapi.dto.ResultadoProcessamento;
import br.com.fiapx.videoapi.processamento.CompactadorZip;
import br.com.fiapx.videoapi.processamento.ExtratorDeFrames;
import br.com.fiapx.videoapi.processamento.ProcessamentoException;

class ProcessamentoVideoServiceTest {

    private static final ZoneId FUSO = ZoneId.of("America/Sao_Paulo");

    @TempDir
    Path raiz;

    private ArmazenamentoProperties pastas;
    private ExtratorDeFrames extrator;
    private CompactadorZip compactador;
    private ProcessamentoVideoService servico;

    @BeforeEach
    void configurar() {
        pastas = new ArmazenamentoProperties(raiz.resolve("uploads"), raiz.resolve("outputs"), raiz.resolve("temp"));
        extrator = mock(ExtratorDeFrames.class);
        compactador = mock(CompactadorZip.class);
        Clock relogio = Clock.fixed(LocalDateTime.of(2026, 12, 8, 14, 30, 5).atZone(FUSO).toInstant(), FUSO);
        servico = new ProcessamentoVideoService(pastas, extrator, compactador, relogio);
    }

    @Test
    void processaOVideoEApagaOOriginal() {
        Path video = pastas.uploads().resolve("20261208_143005_aula.mp4");
        Path pastaFrames = pastas.temp().resolve("20261208_143005");
        when(extrator.extrair(video, pastaFrames))
                .thenReturn(List.of(pastaFrames.resolve("frame_0001.png"), pastaFrames.resolve("frame_0002.png")));

        ResultadoProcessamento resultado = servico.processar("aula.mp4", conteudo());

        assertThat(resultado.success()).isTrue();
        assertThat(resultado.zipPath()).isEqualTo("frames_20261208_143005.zip");
        assertThat(resultado.frameCount()).isEqualTo(2);
        assertThat(resultado.images()).containsExactly("frame_0001.png", "frame_0002.png");
        verify(compactador).compactar(any(), eq(pastas.outputs().resolve("frames_20261208_143005.zip")));
        assertThat(video).doesNotExist();
    }

    @Test
    void devolveErroQuandoOFfmpegFalhaEMantemOVideo() {
        when(extrator.extrair(any(), any())).thenThrow(new ProcessamentoException("Erro no ffmpeg (codigo 1)"));

        ResultadoProcessamento resultado = servico.processar("aula.mp4", conteudo());

        assertThat(resultado.success()).isFalse();
        assertThat(resultado.message()).contains("Erro no ffmpeg");
        assertThat(resultado.zipPath()).isNull();
        verify(compactador, never()).compactar(any(), any());
        assertThat(pastas.uploads().resolve("20261208_143005_aula.mp4")).exists();
    }

    @Test
    void apagaAPastaTemporariaMesmoComErro() throws IOException {
        Path pastaFrames = pastas.temp().resolve("20261208_143005");
        when(extrator.extrair(any(), any())).thenAnswer(chamada -> {
            Files.createDirectories(pastaFrames);
            Files.writeString(pastaFrames.resolve("frame_0001.png"), "x");
            throw new ProcessamentoException("falhou");
        });

        servico.processar("aula.mp4", conteudo());

        assertThat(pastaFrames).doesNotExist();
    }

    @Test
    void recusaArquivoQueNaoEVideo() {
        InputStream arquivo = conteudo();

        assertThatThrownBy(() -> servico.processar("foto.png", arquivo))
                .isInstanceOf(VideoInvalidoException.class)
                .hasMessageContaining("Formato de arquivo não suportado");
        verify(extrator, never()).extrair(any(), any());
    }

    @Test
    void listaSoOsZipsDoMaisNovoParaOMaisAntigo() throws IOException {
        Files.createDirectories(pastas.outputs());
        Files.writeString(pastas.outputs().resolve("frames_20261208_100000.zip"), "a");
        Files.writeString(pastas.outputs().resolve("frames_20261208_110000.zip"), "bb");
        Files.writeString(pastas.outputs().resolve("anotacao.txt"), "ignorar");

        List<ArquivoZip> zips = servico.listarZips();

        assertThat(zips).extracting(ArquivoZip::filename)
                .containsExactly("frames_20261208_110000.zip", "frames_20261208_100000.zip");
        assertThat(zips.getFirst().size()).isEqualTo(2);
        assertThat(zips.getFirst().downloadUrl()).isEqualTo("/download/frames_20261208_110000.zip");
    }

    @Test
    void listaVaziaQuandoAPastaAindaNaoExiste() {
        assertThat(servico.listarZips()).isEmpty();
    }

    @Test
    void localizaZipExistenteENaoSaiDaPasta() throws IOException {
        Files.createDirectories(pastas.outputs());
        Files.writeString(pastas.outputs().resolve("frames.zip"), "zip");
        Files.writeString(raiz.resolve("segredo.txt"), "nao pode baixar");

        assertThat(servico.localizarZip("frames.zip")).isPresent();
        assertThat(servico.localizarZip("nao-existe.zip")).isEmpty();
        assertThat(servico.localizarZip("../segredo.txt")).isEmpty();
    }

    private static InputStream conteudo() {
        return new ByteArrayInputStream("conteudo do video".getBytes());
    }
}
