package br.com.fiapx.videoapi.service;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import br.com.fiapx.videoapi.config.ArmazenamentoProperties;
import br.com.fiapx.videoapi.dto.ArquivoZip;
import br.com.fiapx.videoapi.dto.ResultadoProcessamento;
import br.com.fiapx.videoapi.processamento.CompactadorZip;
import br.com.fiapx.videoapi.processamento.ExtratorDeFrames;
import br.com.fiapx.videoapi.processamento.ProcessamentoException;
import br.com.fiapx.videoapi.processamento.ValidadorDeVideo;

/**
 * Versao inicial, com o mesmo comportamento do projeto base em Go: o video e
 * processado dentro da propria requisicao e os arquivos ficam no disco local.
 * As proximas etapas tiram o processamento daqui (fila + video-processor).
 */
@Service
public class ProcessamentoVideoService {

    private static final Logger log = LoggerFactory.getLogger(ProcessamentoVideoService.class);
    private static final DateTimeFormatter CARIMBO = DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss");
    private static final DateTimeFormatter DATA_ARQUIVO = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final ArmazenamentoProperties pastas;
    private final ExtratorDeFrames extrator;
    private final CompactadorZip compactador;
    private final Clock relogio;

    public ProcessamentoVideoService(ArmazenamentoProperties pastas, ExtratorDeFrames extrator,
                                     CompactadorZip compactador, Clock relogio) {
        this.pastas = pastas;
        this.extrator = extrator;
        this.compactador = compactador;
        this.relogio = relogio;
    }

    /**
     * Salva o video, extrai os frames e gera o zip.
     *
     * @throws VideoInvalidoException se a extensao nao for de video
     * @throws UncheckedIOException   se nao conseguir salvar o video
     */
    public ResultadoProcessamento processar(String nomeOriginal, InputStream conteudo) {
        if (!ValidadorDeVideo.extensaoValida(nomeOriginal)) {
            throw new VideoInvalidoException("Formato de arquivo não suportado. Use: mp4, avi, mov, mkv");
        }

        String carimbo = LocalDateTime.now(relogio).format(CARIMBO);
        Path video = salvar(carimbo + "_" + Path.of(nomeOriginal).getFileName(), conteudo);
        Path pastaFrames = pastas.temp().resolve(carimbo);

        log.info("Iniciando processamento: {}", video);
        try {
            List<Path> frames = extrator.extrair(video, pastaFrames);
            log.info("Extraidos {} frames", frames.size());

            String nomeZip = "frames_" + carimbo + ".zip";
            compactador.compactar(frames, pastas.outputs().resolve(nomeZip));
            log.info("ZIP criado: {}", nomeZip);

            apagar(video);
            return ResultadoProcessamento.sucesso(nomeZip,
                    frames.stream().map(frame -> frame.getFileName().toString()).toList());
        } catch (ProcessamentoException e) {
            log.warn("Falha no processamento de {}: {}", video, e.getMessage());
            return ResultadoProcessamento.erro(e.getMessage());
        } finally {
            apagarPasta(pastaFrames);
        }
    }

    /** Zips gerados, do mais novo para o mais antigo. */
    public List<ArquivoZip> listarZips() {
        if (!Files.isDirectory(pastas.outputs())) {
            return List.of();
        }
        try (Stream<Path> arquivos = Files.list(pastas.outputs())) {
            return arquivos
                    .filter(arquivo -> arquivo.getFileName().toString().endsWith(".zip"))
                    .sorted(Comparator.comparing((Path arquivo) -> arquivo.getFileName().toString()).reversed())
                    .map(this::descrever)
                    .toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Erro ao listar arquivos", e);
        }
    }

    /** Localiza um zip pelo nome, sem permitir sair da pasta de saida (ex.: "../"). */
    public Optional<Path> localizarZip(String nomeArquivo) {
        Path pasta = pastas.outputs().toAbsolutePath().normalize();
        Path arquivo = pasta.resolve(nomeArquivo).normalize();
        if (!arquivo.startsWith(pasta) || !Files.isRegularFile(arquivo)) {
            return Optional.empty();
        }
        return Optional.of(arquivo);
    }

    private Path salvar(String nomeArquivo, InputStream conteudo) {
        try {
            Files.createDirectories(pastas.uploads());
            Path destino = pastas.uploads().resolve(nomeArquivo);
            Files.copy(conteudo, destino, StandardCopyOption.REPLACE_EXISTING);
            return destino;
        } catch (IOException e) {
            throw new UncheckedIOException("Erro ao salvar arquivo: " + e.getMessage(), e);
        }
    }

    private ArquivoZip descrever(Path zip) {
        try {
            String criadoEm = LocalDateTime
                    .ofInstant(Files.getLastModifiedTime(zip).toInstant(), ZoneId.systemDefault())
                    .format(DATA_ARQUIVO);
            String nome = zip.getFileName().toString();
            return new ArquivoZip(nome, Files.size(zip), criadoEm, "/download/" + nome);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static void apagar(Path arquivo) {
        try {
            Files.deleteIfExists(arquivo);
        } catch (IOException e) {
            log.warn("Nao foi possivel apagar {}", arquivo);
        }
    }

    private static void apagarPasta(Path pasta) {
        if (!Files.exists(pasta)) {
            return;
        }
        try (Stream<Path> arquivos = Files.walk(pasta)) {
            arquivos.sorted(Comparator.reverseOrder()).forEach(ProcessamentoVideoService::apagar);
        } catch (IOException e) {
            log.warn("Nao foi possivel apagar a pasta temporaria {}", pasta);
        }
    }
}
