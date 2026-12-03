package com.echocache.echocache.cache;

import java.util.Optional;

public interface ExactCache {
    Optional<String> get(String normalizedPrompt);
    void put(String normalizedPrompt, String answer);
}
