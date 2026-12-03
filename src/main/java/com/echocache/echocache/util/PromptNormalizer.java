package com.echocache.echocache.util;

public final class PromptNormalizer {

    private PromptNormalizer(){

    }

    public static String normalize(String prompt){
        return prompt.trim().toLowerCase().replaceAll("\\s+", " ").replaceAll("[?.!]+$", "");
    }
}

//normalize the incoming prompt so that the semantic search is efficient

