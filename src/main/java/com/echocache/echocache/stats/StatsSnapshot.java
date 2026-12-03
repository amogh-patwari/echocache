package com.echocache.echocache.stats;

public record StatsSnapshot(long totalRequests, long exactHits, long semanticHits, long llmCalls,
                            double hitRate, double avgLatencyMsCache, double avgLatencyMsLlm,
                            double moneySavedUsd) {

}
// A typical dto for sending the stats after the calculation of the cost saved
