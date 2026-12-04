package com.echocache.echocache.util;

public final class PromptNormalizer {

    private PromptNormalizer() {
    }

    public static String normalize(String prompt) {
        if (prompt == null || prompt.isBlank()) {
            return "";
        }
        return prompt.trim()
                .toLowerCase()
                .replaceAll("\\s+", " ")
                .replaceAll("[?.!]+$", "")
                .trim();
    }
}

//normalize the incoming prompt so that the semantic search is efficient

