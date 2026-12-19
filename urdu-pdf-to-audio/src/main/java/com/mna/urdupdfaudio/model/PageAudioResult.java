package com.mna.urdupdfaudio.model;

public record PageAudioResult(
        int pageNumber,
        PageStatus status,
        int characterCount,
        String audioFileName,
        String audioFilePath,
        long fileSizeBytes,
        String downloadUrl,
        String message
) {
}
