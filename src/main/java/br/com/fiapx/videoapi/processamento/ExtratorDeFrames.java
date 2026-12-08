package br.com.fiapx.videoapi.processamento;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

/**
 * Extrai as imagens de um video chamando o ffmpeg, como no projeto base em Go:
 * {@code ffmpeg -i <video> -vf fps=<n> -y <pasta>/frame_%04d.png}.
 * <p>
 * Classe sem dependencia do Spring, para ser testada e reaproveitada no
 * video-processor quando o processamento sair da API.
 */
public class ExtratorDeFrames {

    private final String comandoFfmpeg;
    private final int framesPorSegundo;

    public ExtratorDeFrames(String comandoFfmpeg, int framesPorSegundo) {
        this.comandoFfmpeg = comandoFfmpeg;
        this.framesPorSegundo = framesPorSegundo;
    }

    /**
     * Gera os frames em {@code pastaDestino} e devolve os arquivos em ordem.
     *
     * @throws ProcessamentoException se o ffmpeg falhar ou nao gerar nenhum frame
     */
    public List<Path> extrair(Path video, Path pastaDestino) {
        try {
            Files.createDirectories(pastaDestino);
            Process processo = new ProcessBuilder(
                    comandoFfmpeg,
                    "-i", video.toString(),
                    "-vf", "fps=" + framesPorSegundo,
                    "-y",
                    pastaDestino.resolve("frame_%04d.png").toString())
                    .redirectErrorStream(true)
                    .start();

            // A saida precisa ser lida ate o fim: se o buffer encher, o ffmpeg trava.
            String saida = new String(processo.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            int codigo = processo.waitFor();
            if (codigo != 0) {
                throw new ProcessamentoException("Erro no ffmpeg (codigo " + codigo + "): " + ultimasLinhas(saida));
            }

            List<Path> frames = listarFrames(pastaDestino);
            if (frames.isEmpty()) {
                throw new ProcessamentoException("Nenhum frame foi extraido do video");
            }
            return frames;
        } catch (IOException e) {
            throw new ProcessamentoException("Nao foi possivel executar o ffmpeg: " + e.getMessage(), e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ProcessamentoException("Processamento interrompido", e);
        }
    }

    private static List<Path> listarFrames(Path pasta) throws IOException {
        try (Stream<Path> arquivos = Files.list(pasta)) {
            return arquivos
                    .filter(arquivo -> arquivo.getFileName().toString().endsWith(".png"))
                    .sorted()
                    .toList();
        }
    }

    /** O ffmpeg escreve muito; para a mensagem de erro bastam as ultimas linhas. */
    private static String ultimasLinhas(String saida) {
        List<String> linhas = saida.lines().toList();
        return String.join("\n", linhas.subList(Math.max(0, linhas.size() - 5), linhas.size()));
    }
}
