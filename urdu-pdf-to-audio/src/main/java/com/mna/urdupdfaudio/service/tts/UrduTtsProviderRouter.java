package com.mna.urdupdfaudio.service.tts;

import com.mna.urdupdfaudio.config.AppProperties;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Component
public class UrduTtsProviderRouter {

    private final Map<String, UrduTtsProvider> providers;
    private final String defaultProviderName;

    public UrduTtsProviderRouter(List<UrduTtsProvider> providerList, AppProperties appProperties) {
        this.providers = providerList.stream()
                .collect(Collectors.toUnmodifiableMap(
                        p -> p.name().toLowerCase(Locale.ROOT),
                        Function.identity()
                ));
        this.defaultProviderName = appProperties.tts().provider().toLowerCase(Locale.ROOT);
    }

    public UrduTtsProvider resolve(String overrideProviderName) {
        String key = (overrideProviderName == null || overrideProviderName.isBlank())
                ? defaultProviderName
                : overrideProviderName.trim().toLowerCase(Locale.ROOT);

        UrduTtsProvider provider = providers.get(key);
        if (provider == null) {
            throw new IllegalArgumentException(
                    "Unsupported TTS provider: '" + key + "'. Available providers: " + providers.keySet());
        }
        return provider;
    }

    public List<String> availableProviders() {
        return providers.keySet().stream().sorted().toList();
    }
}
