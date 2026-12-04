package com.echocache.echocache.cache;



import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Component
@ConditionalOnProperty(name = "echocache.semantic.enabled", havingValue = "true")
public class PgVectorSemanticCache implements SemanticCache {

    private static final Logger log = LoggerFactory.getLogger(PgVectorSemanticCache.class);

    private record Hit(String answer, double similarity) {}

    private final JdbcTemplate jdbc;
    private final EmbeddingClient embeddings;
    private final double threshold;
    private final int dimensions;

    public PgVectorSemanticCache(JdbcTemplate jdbc, EmbeddingClient embeddings,
                                 @Value("${echocache.semantic.similarity-threshold}") double threshold,
                                 @Value("${echocache.semantic.dimensions}") int dimensions) {
        this.jdbc = jdbc;
        this.embeddings = embeddings;
        this.threshold = threshold;
        this.dimensions = dimensions;
    }

    @PostConstruct
    void init() {
        jdbc.execute("CREATE EXTENSION IF NOT EXISTS vector");
        jdbc.execute("""
                CREATE TABLE IF NOT EXISTS semantic_cache (
                    id BIGSERIAL PRIMARY KEY,
                    prompt TEXT NOT NULL,
                    answer TEXT NOT NULL,
                    embedding vector(%d) NOT NULL,
                    created_at TIMESTAMPTZ NOT NULL DEFAULT now()
                )""".formatted(dimensions));
        jdbc.execute("CREATE INDEX IF NOT EXISTS semantic_cache_embedding_idx "
                + "ON semantic_cache USING hnsw (embedding vector_cosine_ops)");
    }

    @Override
    public Optional<String> lookup(String normalizedPrompt) {
        try {
            String vec = toVectorLiteral(embeddings.embed(normalizedPrompt));
            List<Hit> hits = jdbc.query(
                    "SELECT answer, 1 - (embedding <=> ?::vector) AS similarity "
                            + "FROM semantic_cache ORDER BY embedding <=> ?::vector LIMIT 1",
                    (rs, i) -> new Hit(rs.getString("answer"), rs.getDouble("similarity")),
                    vec, vec);
            if (!hits.isEmpty()) log.info("closest similarity={}", hits.get(0).similarity());
            if (!hits.isEmpty() && hits.get(0).similarity() >= threshold) {
                log.info("semantic hit, similarity={}", hits.get(0).similarity());
                return Optional.of(hits.get(0).answer());
            }
            return Optional.empty();
        } catch (Exception e) {
            log.warn("semantic lookup failed: {}", e.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void store(String normalizedPrompt, String answer) {
        try {
            String vec = toVectorLiteral(embeddings.embed(normalizedPrompt));
            jdbc.update("INSERT INTO semantic_cache (prompt, answer, embedding) VALUES (?, ?, ?::vector)",
                    normalizedPrompt, answer, vec);
        } catch (Exception e) {
            log.warn("semantic store failed: {}", e.getMessage());
        }
    }

    private static String toVectorLiteral(List<Double> v) {
        return v.stream().map(String::valueOf).collect(Collectors.joining(",", "[", "]"));
    }
}