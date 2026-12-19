package com.mna.urdupdfaudio;

import com.mna.urdupdfaudio.config.AppProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(AppProperties.class)
public class UrduPdfToAudioApplication {

    public static void main(String[] args) {
        SpringApplication.run(UrduPdfToAudioApplication.class, args);
    }
}
