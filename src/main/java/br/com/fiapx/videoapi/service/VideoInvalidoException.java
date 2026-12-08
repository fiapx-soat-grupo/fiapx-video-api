package br.com.fiapx.videoapi.service;

/** O arquivo enviado nao e um video aceito. Vira HTTP 400. */
public class VideoInvalidoException extends RuntimeException {

    public VideoInvalidoException(String mensagem) {
        super(mensagem);
    }
}
