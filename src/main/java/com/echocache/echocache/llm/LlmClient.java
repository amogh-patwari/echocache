package com.echocache.echocache.llm;

public interface LlmClient {
    LlmResult complete(String prompt);
}