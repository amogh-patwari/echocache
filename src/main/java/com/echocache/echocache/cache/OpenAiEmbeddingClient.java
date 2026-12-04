package com.echocache.echocache.cache;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.time.Duration;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "echocache.semantic.enabled", havingValue = "true")
public class OpenAiEmbeddingClient implements EmbeddingClient {

    private final RestClient client;
    private final String model;
    private final int dimensions;

    private final Map<String, List<Double>> memo = Collections.synchronizedMap(
            new LinkedHashMap<>(16, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, List<Double>> e) {
                    return size() > 200;
                }
            });

    public OpenAiEmbeddingClient(@Value("${echocache.embedding.base-url}") String baseUrl,
                                 @Value("${echocache.embedding.api-key}") String apiKey,
                                 @Value("${echocache.embedding.model}") String model,
                                 @Value("${echocache.embedding.dimensions:0}") int dimensions) {
        this.model = model;
        this.dimensions = dimensions;
        JdkClientHttpRequestFactory factory = new JdkClientHttpRequestFactory(
                HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(20));
        this.client = RestClient.builder()
                .baseUrl(baseUrl)
                .defaultHeader(HttpHeaders.AUTHORIZATION, "Bearer " + apiKey)
                .requestFactory(factory)
                .build();
    }

    @Override
    @SuppressWarnings("unchecked")
    public List<Double> embed(String text) {
        List<Double> cached = memo.get(text);
        if (cached != null) return cached;

        Map<String, Object> body = new HashMap<>();
        body.put("model", model);
        body.put("input", text);
        if (dimensions > 0) body.put("dimensions", dimensions);

        Map<String, Object> resp = client.post()
                .uri("/embeddings")
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(Map.class);

        List<Map<String, Object>> data = (List<Map<String, Object>>) resp.get("data");
        List<Number> raw = (List<Number>) data.get(0).get("embedding");
        List<Double> vector = fit(raw.stream().map(Number::doubleValue).toList());
        memo.put(text, vector);
        return vector;
    }

    /** If the API ignored 'dimensions', keep the first N numbers and rescale to length 1. */
    private List<Double> fit(List<Double> v) {
        if (dimensions <= 0 || v.size() <= dimensions) return v;
        List<Double> cut = v.subList(0, dimensions);
        double norm = Math.sqrt(cut.stream().mapToDouble(d -> d * d).sum());
        if (norm == 0) return List.copyOf(cut);
        return cut.stream().map(d -> d / norm).toList();
    }
}