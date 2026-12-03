package com.echocache.echocache.cache;

import java.util.Optional;


public interface SemanticCache {

    Optional<String> lookup(String normalizedPrompt);


    void store(String normalizedPrompt, String answer);
}
