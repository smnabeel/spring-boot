package com.mna.urdupdfaudio.model;

public enum AudioFormat {
    MP3("mp3", "audio/mpeg", "audio-24khz-48kbitrate-mono-mp3"),
    WAV("wav", "audio/wav", "riff-24khz-16bit-mono-pcm");

    private final String extension;
    private final String contentType;
    private final String azureOutputFormat;

    AudioFormat(String extension, String contentType, String azureOutputFormat) {
        this.extension = extension;
        this.contentType = contentType;
        this.azureOutputFormat = azureOutputFormat;
    }

    public String extension() {
        return extension;
    }

    public String contentType() {
        return contentType;
    }

    public String azureOutputFormat() {
        return azureOutputFormat;
    }

    public static AudioFormat fromExtension(String ext) {
        if (ext == null || ext.isBlank()) {
            return MP3;
        }
        String normalized = ext.trim().toLowerCase();
        for (AudioFormat format : values()) {
            if (format.extension.equals(normalized)) {
                return format;
            }
        }
        throw new IllegalArgumentException("Unsupported audio format: " + ext + ". Supported: mp3, wav");
    }
}
