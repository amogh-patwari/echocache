package com.echocache.echocache.stats;



import com.echocache.echocache.api.dto.CacheSource;

public interface StatsRecorder {
    void record(CacheSource source, long latencyMs);
    StatsSnapshot snapshot();
}

//used interface for decoupling(loosely coupled is a better practice for future changes and in general)



