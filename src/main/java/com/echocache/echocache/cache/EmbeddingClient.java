package com.echocache.echocache.cache;

import java.util.List;

public interface EmbeddingClient {
    List<Double> embed(String text);
}
