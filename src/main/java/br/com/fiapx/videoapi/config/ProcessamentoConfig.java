package br.com.fiapx.videoapi.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import br.com.fiapx.videoapi.processamento.CompactadorZip;
import br.com.fiapx.videoapi.processamento.ExtratorDeFrames;

/** Registra as classes de processamento (que nao dependem do Spring) como beans. */
@Configuration
public class ProcessamentoConfig {

    @Bean
    ExtratorDeFrames extratorDeFrames(ProcessamentoProperties propriedades) {
        return new ExtratorDeFrames(propriedades.ffmpeg(), propriedades.framesPorSegundo());
    }

    @Bean
    CompactadorZip compactadorZip() {
        return new CompactadorZip();
    }
}
