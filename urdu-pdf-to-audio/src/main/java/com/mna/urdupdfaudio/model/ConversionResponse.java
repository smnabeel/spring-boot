package com.mna.urdupdfaudio.model;

import java.time.Instant;
import java.util.List;

public record ConversionResponse(
        String jobId,
        String sourceFileName,
        int totalPdfPages,
        int processedPages,
        int convertedPages,
        int skippedPages,
        String provider,
        String locale,
        String voice,
        AudioFormat format,
        String outputDirectory,
        String zipDownloadUrl,
        Instant createdAt,
        List<PageAudioResult> pages
) {
}
