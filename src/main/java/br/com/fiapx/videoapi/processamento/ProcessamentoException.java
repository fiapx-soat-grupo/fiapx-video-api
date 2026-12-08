package br.com.fiapx.videoapi.processamento;

/** Falha ao extrair os frames ou ao gerar o zip. */
public class ProcessamentoException extends RuntimeException {

    public ProcessamentoException(String mensagem) {
        super(mensagem);
    }

    public ProcessamentoException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
