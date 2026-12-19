package com.mna.urdupdfaudio.config;

import com.mna.urdupdfaudio.model.AudioFormat;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app")
public record AppProperties(
        String outputDir,
        TtsProperties tts
) {
    public AppProperties {
        if (outputDir == null || outputDir.isBlank()) {
            outputDir = "./output";
        }
        if (tts == null) {
            tts = new TtsProperties(null, null, null, null, null, null, null, null);
        }
    }

    public record TtsProperties(
            String provider,
            String locale,
            String voice,
            AudioFormat format,
            String rate,
            String pitch,
            AzureProperties azure,
            EdgeCliProperties edgeCli
    ) {
        public TtsProperties {
            if (provider == null || provider.isBlank()) {
                provider = "azure";
            }
            if (locale == null || locale.isBlank()) {
                locale = "ur-PK";
            }
            if (voice == null || voice.isBlank()) {
                voice = "ur-PK-UzmaNeural";
            }
            if (format == null) {
                format = AudioFormat.MP3;
            }
            if (rate == null || rate.isBlank()) {
                rate = "+0%";
            }
            if (pitch == null || pitch.isBlank()) {
                pitch = "+0Hz";
            }
            if (azure == null) {
                azure = new AzureProperties(null, null, null);
            }
            if (edgeCli == null) {
                edgeCli = new EdgeCliProperties(null, 120);
            }
        }
    }

    public record AzureProperties(
            String endpoint,
            String region,
            String subscriptionKey
    ) {
        public AzureProperties {
            if (region == null || region.isBlank()) {
                region = "centralus";
            }
        }

        public String resolvedEndpoint() {
            if (endpoint != null && !endpoint.isBlank()) {
                return endpoint;
            }
            return "https://" + region + ".tts.speech.microsoft.com/cognitiveservices/v1";
        }
    }

    public record EdgeCliProperties(
            String command,
            int timeoutSeconds
    ) {
        public EdgeCliProperties {
            if (command == null || command.isBlank()) {
                command = "edge-tts";
            }
            if (timeoutSeconds <= 0) {
                timeoutSeconds = 120;
            }
        }
    }
}
