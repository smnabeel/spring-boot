package com.mna.urdupdfaudio.service.tts;

import com.mna.urdupdfaudio.model.AudioFormat;

public record TtsRequest(
        String text,
        String locale,
        String voice,
        AudioFormat format,
        String rate,
        String pitch
) {
}
