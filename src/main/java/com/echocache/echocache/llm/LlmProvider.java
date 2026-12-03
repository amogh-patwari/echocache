package com.echocache.echocache.llm;



public interface LlmProvider {
    String name();
    String complete(String prompt) throws Exception;
}