package com.echocache.echocache.api;


import com.echocache.echocache.stats.StatsRecorder;
import com.echocache.echocache.stats.StatsSnapshot;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class StatsController {

    private final StatsRecorder stats;

    public StatsController(StatsRecorder stats) {
        this.stats = stats;
    }

    @GetMapping("/stats")
    public StatsSnapshot stats() {
        return stats.snapshot();
    }
}