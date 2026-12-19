package com.mna.urdupdfaudio.service.tts;

import com.mna.urdupdfaudio.exception.PdfConversionException;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Offline test/demo TTS provider that writes a valid minimal PCM WAV file per page.
 * Intended for local verification and automated tests without external TTS credentials.
 */
@Component
public class MockUrduTtsProvider implements UrduTtsProvider {

    private static final String PROVIDER_NAME = "mock";
    private static final int SAMPLE_RATE = 16_000;
    private static final int CHANNELS = 1;
    private static final int BITS_PER_SAMPLE = 16;

    @Override
    public String name() {
        return PROVIDER_NAME;
    }

    @Override
    public void synthesizeToFile(TtsRequest request, Path outputFile) {
        try {
            Files.createDirectories(outputFile.getParent());
            // Duration proportional to text length, bounded between 0.5s and 3s
            double seconds = Math.min(3.0, Math.max(0.5, request.text().length() * 0.02));
            byte[] wav = createSilentWav(seconds);
            Files.write(outputFile, wav);
        } catch (IOException ex) {
            throw new PdfConversionException("Failed to write mock audio file: " + outputFile, ex);
        }
    }

    private byte[] createSilentWav(double durationSeconds) throws IOException {
        int numSamples = (int) (SAMPLE_RATE * durationSeconds);
        int byteRate = SAMPLE_RATE * CHANNELS * BITS_PER_SAMPLE / 8;
        int blockAlign = CHANNELS * BITS_PER_SAMPLE / 8;
        int dataSize = numSamples * blockAlign;

        ByteArrayOutputStream baos = new ByteArrayOutputStream(44 + dataSize);
        DataOutputStream out = new DataOutputStream(baos);

        out.write("RIFF".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(out, 36 + dataSize);
        out.write("WAVE".getBytes(StandardCharsets.US_ASCII));

        out.write("fmt ".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(out, 16); // PCM subchunk size
        writeShortLE(out, (short) 1); // PCM format
        writeShortLE(out, (short) CHANNELS);
        writeIntLE(out, SAMPLE_RATE);
        writeIntLE(out, byteRate);
        writeShortLE(out, (short) blockAlign);
        writeShortLE(out, (short) BITS_PER_SAMPLE);

        out.write("data".getBytes(StandardCharsets.US_ASCII));
        writeIntLE(out, dataSize);
        out.write(new byte[dataSize]);

        return baos.toByteArray();
    }

    private void writeIntLE(DataOutputStream out, int value) throws IOException {
        out.writeByte(value & 0xFF);
        out.writeByte((value >> 8) & 0xFF);
        out.writeByte((value >> 16) & 0xFF);
        out.writeByte((value >> 24) & 0xFF);
    }

    private void writeShortLE(DataOutputStream out, short value) throws IOException {
        out.writeByte(value & 0xFF);
        out.writeByte((value >> 8) & 0xFF);
    }
}
