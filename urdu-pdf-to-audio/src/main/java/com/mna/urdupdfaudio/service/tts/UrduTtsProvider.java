package com.mna.urdupdfaudio.service.tts;

import java.nio.file.Path;

public interface UrduTtsProvider {

    String name();

    void synthesizeToFile(TtsRequest request, Path outputFile);
}
