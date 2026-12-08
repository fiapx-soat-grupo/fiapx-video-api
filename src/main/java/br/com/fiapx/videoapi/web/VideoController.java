package br.com.fiapx.videoapi.web;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Path;

import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

import br.com.fiapx.videoapi.dto.ListaArquivos;
import br.com.fiapx.videoapi.dto.ResultadoProcessamento;
import br.com.fiapx.videoapi.service.ProcessamentoVideoService;
import br.com.fiapx.videoapi.service.VideoInvalidoException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Mesmas rotas do projeto base: {@code POST /upload}, {@code GET /download/{arquivo}}
 * e {@code GET /api/status}. A pagina de upload e o {@code static/index.html}.
 */
@RestController
@Tag(name = "Videos", description = "Upload, processamento e download (versao inicial, sincrona)")
public class VideoController {

    private final ProcessamentoVideoService servico;

    public VideoController(ProcessamentoVideoService servico) {
        this.servico = servico;
    }

    @Operation(summary = "Envia um video e devolve o zip com uma imagem por segundo")
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ResultadoProcessamento> upload(@RequestParam("video") MultipartFile video) {
        try (InputStream conteudo = video.getInputStream()) {
            return ResponseEntity.ok(servico.processar(video.getOriginalFilename(), conteudo));
        } catch (IOException e) {
            throw new UncheckedIOException("Erro ao receber arquivo: " + e.getMessage(), e);
        }
    }

    @Operation(summary = "Baixa um zip gerado")
    @GetMapping("/download/{arquivo}")
    public ResponseEntity<Resource> download(@PathVariable String arquivo) {
        return servico.localizarZip(arquivo)
                .map(VideoController::anexo)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @Operation(summary = "Lista os zips disponiveis")
    @GetMapping("/api/status")
    public ListaArquivos status() {
        return ListaArquivos.de(servico.listarZips());
    }

    @ExceptionHandler(VideoInvalidoException.class)
    ResponseEntity<ResultadoProcessamento> videoInvalido(VideoInvalidoException e) {
        return ResponseEntity.badRequest().body(ResultadoProcessamento.erro(e.getMessage()));
    }

    @ExceptionHandler(MissingServletRequestPartException.class)
    ResponseEntity<ResultadoProcessamento> semArquivo(MissingServletRequestPartException e) {
        return ResponseEntity.badRequest().body(ResultadoProcessamento.erro("Erro ao receber arquivo: campo 'video' ausente"));
    }

    @ExceptionHandler(UncheckedIOException.class)
    ResponseEntity<ResultadoProcessamento> erroDeArquivo(UncheckedIOException e) {
        return ResponseEntity.internalServerError().body(ResultadoProcessamento.erro(e.getMessage()));
    }

    private static ResponseEntity<Resource> anexo(Path zip) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(zip.getFileName().toString()).build().toString())
                .contentType(MediaType.parseMediaType("application/zip"))
                .body(new FileSystemResource(zip));
    }
}
