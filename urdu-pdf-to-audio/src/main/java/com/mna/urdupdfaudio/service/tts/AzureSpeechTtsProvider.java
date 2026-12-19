package com.mna.urdupdfaudio.service.tts;

import com.mna.urdupdfaudio.config.AppProperties;
import com.mna.urdupdfaudio.exception.PdfConversionException;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Text-to-Speech provider backed by Azure AI Speech REST API.
 * Supports Pakistan Urdu neural voices such as {@code ur-PK-UzmaNeural} and {@code ur-PK-AsadNeural}.
 */
@Component
public class AzureSpeechTtsProvider implements UrduTtsProvider {

    private static final String PROVIDER_NAME = "azure";

    private final AppProperties.AzureProperties azureProperties;
    private final RestClient restClient;

    public AzureSpeechTtsProvider(AppProperties appProperties) {
        this.azureProperties = appProperties.tts().azure();
        this.restClient = RestClient.create();
    }

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public void synthesizeToFile(TtsRequest request, Path outputFile) {
        String key = azureProperties.subscriptionKey();
        if (key == null || key.isBlank()) {
            throw new PdfConversionException(
                    "Azure Speech subscription key is not configured. Set AZURE_SPEECH_KEY or switch app.tts.provider to 'edge-cli' or 'mock'.");
        }

        String ssml = buildSsml(request);
        String endpoint = azureProperties.resolvedEndpoint();

        try {
            byte[] audioBytes = restClient.post()
                    .uri(endpoint)
                    .header("Ocp-Apim-Subscription-Key", key)
                    .header("X-Microsoft-OutputFormat", request.format().azureOutputFormat())
                    .header("User-Agent", "urdu-pdf-to-audio")
                    .contentType(MediaType.parseMediaType("application/ssml+xml"))
                    .body(ssml)
                    .retrieve()
                    .body(byte[].class);

            if (audioBytes == null || audioBytes.length == 0) {
                throw new PdfConversionException("Azure Speech returned an empty audio response.");
            }

            Files.createDirectories(outputFile.getParent());
            Files.write(outputFile, audioBytes);
        } catch (RestClientException ex) {
            throw new PdfConversionException("Azure Speech synthesis failed: " + ex.getMessage(), ex);
        } catch (IOException ex) {
            throw new PdfConversionException("Failed to write synthesized audio file: " + outputFile, ex);
        }
    }

    String buildSsml(TtsRequest request) {
        return """
                <speak version="1.0" xmlns="http://www.w3.org/2001/10/synthesis" xml:lang="%s">
                    <voice xml:lang="%s" name="%s">
                        <prosody rate="%s" pitch="%s">%s</prosody>
                    </voice>
                </speak>
                """.formatted(
                escapeXml(request.locale()),
                escapeXml(request.locale()),
                escapeXml(request.voice()),
                escapeXml(request.rate()),
                escapeXml(request.pitch()),
                escapeXml(request.text())
        ).strip();
    }

    private String escapeXml(String input) {
        if (input == null) {
            return "";
        }
        return input
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
