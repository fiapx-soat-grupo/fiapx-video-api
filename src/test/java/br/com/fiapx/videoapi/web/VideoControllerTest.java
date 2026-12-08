package br.com.fiapx.videoapi.web;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import br.com.fiapx.videoapi.dto.ArquivoZip;
import br.com.fiapx.videoapi.dto.ResultadoProcessamento;
import br.com.fiapx.videoapi.service.ProcessamentoVideoService;
import br.com.fiapx.videoapi.service.VideoInvalidoException;

class VideoControllerTest {

    @TempDir
    Path pasta;

    private ProcessamentoVideoService servico;
    private MockMvc mvc;

    @BeforeEach
    void configurar() {
        servico = mock(ProcessamentoVideoService.class);
        mvc = MockMvcBuilders.standaloneSetup(new VideoController(servico)).build();
    }

    @Test
    void uploadDevolveOResultadoComOsNomesDoProjetoBase() throws Exception {
        when(servico.processar(eq("aula.mp4"), any()))
                .thenReturn(ResultadoProcessamento.sucesso("frames_1.zip", List.of("frame_0001.png")));

        mvc.perform(multipart("/upload").file(video("aula.mp4")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.zip_path").value("frames_1.zip"))
                .andExpect(jsonPath("$.frame_count").value(1))
                .andExpect(jsonPath("$.images[0]").value("frame_0001.png"));
    }

    @Test
    void uploadComFalhaNoProcessamentoNaoTrazCamposDoZip() throws Exception {
        when(servico.processar(any(), any())).thenReturn(ResultadoProcessamento.erro("Erro no ffmpeg"));

        mvc.perform(multipart("/upload").file(video("aula.mp4")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.message").value("Erro no ffmpeg"))
                .andExpect(jsonPath("$.zip_path").doesNotExist());
    }

    @Test
    void uploadDeArquivoQueNaoEVideoDevolve400() throws Exception {
        when(servico.processar(any(), any())).thenThrow(new VideoInvalidoException("Formato de arquivo não suportado"));

        mvc.perform(multipart("/upload").file(video("foto.png")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false));
    }

    @Test
    void uploadSemOCampoVideoDevolve400() throws Exception {
        mvc.perform(multipart("/upload"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void statusListaOsZips() throws Exception {
        when(servico.listarZips()).thenReturn(List.of(
                new ArquivoZip("frames_1.zip", 10, "2026-12-08 14:30:05", "/download/frames_1.zip")));

        mvc.perform(get("/api/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(1))
                .andExpect(jsonPath("$.files[0].filename").value("frames_1.zip"))
                .andExpect(jsonPath("$.files[0].download_url").value("/download/frames_1.zip"));
    }

    @Test
    void downloadDevolveOZipComoAnexo() throws Exception {
        Path zip = Files.writeString(pasta.resolve("frames_1.zip"), "conteudo");
        when(servico.localizarZip("frames_1.zip")).thenReturn(Optional.of(zip));

        mvc.perform(get("/download/frames_1.zip"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "application/zip"))
                .andExpect(header().string("Content-Disposition", "attachment; filename=\"frames_1.zip\""));
    }

    @Test
    void downloadDeArquivoInexistenteDevolve404() throws Exception {
        when(servico.localizarZip(any())).thenReturn(Optional.empty());

        mvc.perform(get("/download/nao-existe.zip"))
                .andExpect(status().isNotFound());
    }

    private static MockMultipartFile video(String nome) throws IOException {
        return new MockMultipartFile("video", nome, "video/mp4", "conteudo".getBytes());
    }
}
