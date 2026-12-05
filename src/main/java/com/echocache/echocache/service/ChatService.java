package com.echocache.echocache.service;



import com.echocache.echocache.api.dto.CacheSource;
import com.echocache.echocache.api.dto.ChatResponse;
import com.echocache.echocache.cache.ExactCache;
import com.echocache.echocache.cache.SemanticCache;
import com.echocache.echocache.llm.LlmClient;
import com.echocache.echocache.llm.LlmResult;
import com.echocache.echocache.stats.StatsRecorder;
import com.echocache.echocache.util.PromptNormalizer;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class ChatService {

    private final ExactCache exactCache;
    private final SemanticCache semanticCache;
    private final LlmClient llmClient;
    private final StatsRecorder stats;

    public ChatService(ExactCache exactCache, SemanticCache semanticCache,
                       LlmClient llmClient, StatsRecorder stats) {
        this.exactCache = exactCache;
        this.semanticCache = semanticCache;
        this.llmClient = llmClient;
        this.stats = stats;
    }

    public ChatResponse handle(String prompt) {
        long start = System.nanoTime();
        String key = PromptNormalizer.normalize(prompt);

        // 1. identical text already answered
        Optional<String> exact = exactCache.get(key);
        if (exact.isPresent()) {
            return finish(exact.get(), CacheSource.EXACT, "cache", start);
        }

        // 2. different words, same meaning
        Optional<String> semantic = semanticCache.lookup(key);
        if (semantic.isPresent()) {
            exactCache.put(key, semantic.get());
            return finish(semantic.get(), CacheSource.SEMANTIC, "cache", start);
        }

        // 3. real miss: pay for the LLM once, remember in both layers(cache and semantic cache )
        LlmResult result = llmClient.complete(prompt);
        exactCache.put(key, result.answer());
        semanticCache.store(key, result.answer());
        return finish(result.answer(), CacheSource.LLM, result.provider(), start);
    }

    private ChatResponse finish(String answer, CacheSource source, String provider, long startNanos) {
        long ms = (System.nanoTime() - startNanos) / 1_000_000;
        stats.record(source, ms);
        return new ChatResponse(answer, source, ms, provider);
    }
}