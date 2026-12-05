package com.echocache.echocache.llm;



import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class FallbackLlmClient implements LlmClient {

    private static final Logger log = LoggerFactory.getLogger(FallbackLlmClient.class);
    private final List<LlmProvider> providers;

    public FallbackLlmClient(List<LlmProvider> providers) {
        this.providers = providers;
        log.info("LLM providers in order: {}", providers.stream().map(LlmProvider::name).toList());
    }

    @Override
    public LlmResult complete(String prompt) {
        for (LlmProvider p : providers) {
            try {
                return new LlmResult(p.complete(prompt), p.name());
            } catch (Exception e) {
                log.warn("provider '{}' failed, trying next: {}", p.name(), e.getMessage());
            }
        }
        throw new LlmUnavailableException("All LLM providers failed");
    }
}