package com.echocache.echocache.llm;

public class LlmUnavailableException extends RuntimeException {
    public LlmUnavailableException(String message) { super(message); }
}