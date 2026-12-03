package com.echocache.echocache.cache;


import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
@ConditionalOnProperty(name = "echocache.semantic.enabled", havingValue = "false", matchIfMissing = true)
public class NoOpSemanticCache implements SemanticCache {
    @Override public Optional<String> lookup(String normalizedPrompt) { return Optional.empty(); }
    @Override public void store(String normalizedPrompt, String answer) {}
}
