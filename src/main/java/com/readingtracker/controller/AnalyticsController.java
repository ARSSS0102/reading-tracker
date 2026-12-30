package com.readingtracker.controller;

import com.readingtracker.service.AnalyticsService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public Map<String, Object> summary() {
        return analyticsService.getSummary();
    }

    @GetMapping("/monthly")
    public List<Map<String, Object>> monthly() {
        return analyticsService.getMonthlyActivity();
    }

    @GetMapping("/genres")
    public List<Map<String, Object>> genres() {
        return analyticsService.getGenreDistribution();
    }

    @GetMapping("/speed")
    public Map<String, Object> speed() {
        return analyticsService.getReadingSpeed();
    }
}
