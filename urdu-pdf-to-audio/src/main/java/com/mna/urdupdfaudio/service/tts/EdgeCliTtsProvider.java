package com.mna.urdupdfaudio.service.tts;

import com.mna.urdupdfaudio.config.AppProperties;
import com.mna.urdupdfaudio.exception.PdfConversionException;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.TimeUnit;

/**
 * Local CLI provider wrapping {@code edge-tts} (Python package) to synthesize Pakistan Urdu
 * neural voices ({@code ur-PK-UzmaNeural}, {@code ur-PK-AsadNeural}) without requiring an API key.
 * Writes text as a UTF-8 temporary file and passes {@code --file} to preserve Urdu script on Windows.
 */
@Component
public class EdgeCliTtsProvider implements UrduTtsProvider {

    private static final String PROVIDER_NAME = "edge-cli";

    private final AppProperties.EdgeCliProperties properties;

    public EdgeCliTtsProvider(AppProperties appProperties) {
        this.properties = appProperties.tts().edgeCli();
    }

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public void synthesizeToFile(TtsRequest request, Path outputFile) {
        Path tempTextFile = null;
        try {
            Files.createDirectories(outputFile.getParent());
            tempTextFile = Files.createTempFile("urdu-page-", ".txt");
            Files.writeString(tempTextFile, request.text(), StandardCharsets.UTF_8);

            List<String> command = List.of(
                    properties.command(),
                    "--voice", request.voice(),
                    "--rate=" + request.rate(),
                    "--pitch=" + request.pitch(),
                    "--file", tempTextFile.toAbsolutePath().toString(),
                    "--write-media", outputFile.toAbsolutePath().toString()
            );

            Process process = new ProcessBuilder(command)
                    .redirectErrorStream(true)
                    .start();

            boolean finished = process.waitFor(properties.timeoutSeconds(), TimeUnit.SECONDS);
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);

            if (!finished) {
                process.destroyForcibly();
                throw new PdfConversionException(
                        "edge-tts timed out after " + properties.timeoutSeconds() + " seconds.");
            }
            if (process.exitValue() != 0) {
                throw new PdfConversionException(
                        "edge-tts exited with code " + process.exitValue() + ": " + output.strip());
            }
            if (!Files.exists(outputFile) || Files.size(outputFile) == 0) {
                throw new PdfConversionException("edge-tts completed without producing an audio file.");
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new PdfConversionException("edge-tts execution was interrupted.", ex);
        } catch (IOException ex) {
            throw new PdfConversionException(
                    "Failed to run edge-tts command '" + properties.command()
                            + "'. Install it via 'pip install edge-tts' or configure app.tts.provider.", ex);
        } finally {
            if (tempTextFile != null) {
                try {
                    Files.deleteIfExists(tempTextFile);
                } catch (IOException ignored) {
                    // Best-effort cleanup of temp file
                }
            }
        }
    }
}
