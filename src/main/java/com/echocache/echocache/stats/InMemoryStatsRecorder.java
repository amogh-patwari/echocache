package com.echocache.echocache.stats;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.util.concurrent.atomic.AtomicLong;

import com.echocache.echocache.api.dto.CacheSource;

@Component
public class InMemoryStatsRecorder implements StatsRecorder {

    private final AtomicLong exact = new AtomicLong(), semantic = new AtomicLong(), llm = new AtomicLong();
    private final AtomicLong cacheLatencySum = new AtomicLong(), llmLatencySum = new AtomicLong();
    private final double costPerCall;

    public InMemoryStatsRecorder(@Value("${echocache.cost-per-call-usd:0.002}") double costPerCall) {
        this.costPerCall = costPerCall;
    }

    @Override
    public void record(CacheSource source, long latencyMs) {
        switch (source) {
            case EXACT -> { exact.incrementAndGet(); cacheLatencySum.addAndGet(latencyMs); }
            case SEMANTIC -> { semantic.incrementAndGet(); cacheLatencySum.addAndGet(latencyMs); }
            case LLM -> { llm.incrementAndGet(); llmLatencySum.addAndGet(latencyMs); }
        }
    }

    @Override
    public StatsSnapshot snapshot() {
        long e = exact.get(), s = semantic.get(), l = llm.get(), hits = e + s, total = hits + l;
        return new StatsSnapshot(total, e, s, l,
                total == 0 ? 0 : (double) hits / total,
                hits == 0 ? 0 : (double) cacheLatencySum.get() / hits,
                l == 0 ? 0 : (double) llmLatencySum.get() / l,
                hits * costPerCall);
    }
}

//calculating the total cost saved by caching and semantic caching

