package com.readingtracker.service;

import com.readingtracker.model.ReadingHistory;
import com.readingtracker.model.Title;
import com.readingtracker.repository.ReadingHistoryRepository;
import com.readingtracker.repository.TitleRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Аналитический модуль: активность по месяцам, жанры, скорость чтения и прогноз дочитывания.
 */
@Service
public class AnalyticsService {

    private final TitleRepository titleRepository;
    private final ReadingHistoryRepository historyRepository;

    public AnalyticsService(TitleRepository titleRepository, ReadingHistoryRepository historyRepository) {
        this.titleRepository = titleRepository;
        this.historyRepository = historyRepository;
    }

    public Map<String, Object> getSummary() {
        List<Title> titles = titleRepository.findAll();
        List<ReadingHistory> history = historyRepository.findAll();

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (Title.ReadingStatus s : Title.ReadingStatus.values()) {
            byStatus.put(s.name(), titles.stream().filter(t -> t.getStatus() == s).count());
        }

        Map<String, Long> byType = new LinkedHashMap<>();
        for (Title.ContentType t : Title.ContentType.values()) {
            byType.put(t.name(), titles.stream().filter(x -> x.getType() == t).count());
        }

        int totalChaptersRead = history.stream()
                .map(ReadingHistory::getChaptersReadDelta)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();

        double avgRating = titles.stream()
                .map(Title::getRating)
                .filter(r -> r != null && r > 0)
                .mapToInt(Integer::intValue)
                .average()
                .orElse(0.0);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("totalTitles", titles.size());
        summary.put("totalChaptersRead", totalChaptersRead);
        summary.put("totalHistoryEntries", history.size());
        summary.put("byStatus", byStatus);
        summary.put("byType", byType);
        summary.put("avgRating", Math.round(avgRating * 10.0) / 10.0);
        return summary;
    }

    /**
     * График активности чтения по месяцам (последние 12 месяцев).
     */
    public List<Map<String, Object>> getMonthlyActivity() {
        List<ReadingHistory> history = historyRepository.findAll();
        YearMonth now = YearMonth.now();

        Map<YearMonth, Integer> chaptersByMonth = new HashMap<>();
        for (ReadingHistory h : history) {
            if (h.getRecordedAt() == null || h.getChaptersReadDelta() == null) continue;
            YearMonth ym = YearMonth.from(h.getRecordedAt());
            chaptersByMonth.merge(ym, h.getChaptersReadDelta(), Integer::sum);
        }

        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        List<Map<String, Object>> result = new ArrayList<>();
        for (int i = 11; i >= 0; i--) {
            YearMonth ym = now.minusMonths(i);
            Map<String, Object> point = new LinkedHashMap<>();
            point.put("month", ym.format(fmt));
            point.put("chapters", chaptersByMonth.getOrDefault(ym, 0));
            result.add(point);
        }
        return result;
    }

    /**
     * Распределение прочитанных глав по жанрам.
     */
    public List<Map<String, Object>> getGenreDistribution() {
        List<Title> titles = titleRepository.findAll();
        List<ReadingHistory> history = historyRepository.findAll();

        Map<Long, String> genreByTitle = new HashMap<>();
        for (Title t : titles) {
            String genre = (t.getGenre() == null || t.getGenre().isBlank()) ? "Без жанра" : t.getGenre().trim();
            genreByTitle.put(t.getId(), genre);
        }

        Map<String, Integer> chaptersByGenre = new LinkedHashMap<>();
        Map<String, Integer> titlesByGenre = new LinkedHashMap<>();

        for (Title t : titles) {
            String g = genreByTitle.get(t.getId());
            titlesByGenre.merge(g, 1, Integer::sum);
            chaptersByGenre.putIfAbsent(g, 0);
        }
        for (ReadingHistory h : history) {
            if (h.getTitle() == null || h.getChaptersReadDelta() == null) continue;
            String g = genreByTitle.getOrDefault(h.getTitle().getId(), "Без жанра");
            chaptersByGenre.merge(g, h.getChaptersReadDelta(), Integer::sum);
        }

        List<Map<String, Object>> result = new ArrayList<>();
        for (String g : titlesByGenre.keySet()) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("genre", g);
            item.put("titles", titlesByGenre.get(g));
            item.put("chapters", chaptersByGenre.getOrDefault(g, 0));
            result.add(item);
        }
        result.sort((a, b) -> Integer.compare((Integer) b.get("chapters"), (Integer) a.get("chapters")));
        return result;
    }

    /**
     * Средняя скорость чтения (глав в день) и прогноз дочитывания каждой серии.
     */
    public Map<String, Object> getReadingSpeed() {
        List<Title> titles = titleRepository.findAll();
        List<ReadingHistory> allHistory = historyRepository.findAll();

        int totalChapters = allHistory.stream()
                .map(ReadingHistory::getChaptersReadDelta)
                .filter(Objects::nonNull)
                .mapToInt(Integer::intValue)
                .sum();

        double overallAvgPerDay = calculateAvgPerDay(allHistory);

        List<Map<String, Object>> forecasts = new ArrayList<>();
        for (Title t : titles) {
            if (t.getStatus() == Title.ReadingStatus.COMPLETED || t.getStatus() == Title.ReadingStatus.DROPPED) continue;

            List<ReadingHistory> titleHistory = allHistory.stream()
                    .filter(h -> h.getTitle() != null && Objects.equals(h.getTitle().getId(), t.getId()))
                    .collect(Collectors.toList());

            double speed = calculateAvgPerDay(titleHistory);
            int current = t.getCurrentChapter() != null ? t.getCurrentChapter() : 0;
            int total = t.getTotalChapters() != null ? t.getTotalChapters() : 0;
            int remaining = Math.max(0, total - current);

            Map<String, Object> f = new LinkedHashMap<>();
            f.put("titleId", t.getId());
            f.put("name", t.getName());
            f.put("currentChapter", current);
            f.put("totalChapters", total);
            f.put("remainingChapters", remaining);
            f.put("avgChaptersPerDay", Math.round(speed * 100.0) / 100.0);

            if (remaining == 0) {
                f.put("daysToFinish", 0);
                f.put("estimatedFinishDate", LocalDate.now().toString());
            } else if (speed > 0) {
                long days = (long) Math.ceil(remaining / speed);
                f.put("daysToFinish", days);
                f.put("estimatedFinishDate", LocalDate.now().plusDays(days).toString());
            } else {
                f.put("daysToFinish", null);
                f.put("estimatedFinishDate", null);
            }
            forecasts.add(f);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("overallAvgChaptersPerDay", Math.round(overallAvgPerDay * 100.0) / 100.0);
        result.put("totalChaptersRead", totalChapters);
        result.put("forecasts", forecasts);
        return result;
    }

    private double calculateAvgPerDay(List<ReadingHistory> history) {
        if (history.isEmpty()) return 0.0;

        LocalDateTime min = null;
        LocalDateTime max = null;
        int sum = 0;
        for (ReadingHistory h : history) {
            if (h.getRecordedAt() == null) continue;
            if (h.getChaptersReadDelta() != null) sum += h.getChaptersReadDelta();
            if (min == null || h.getRecordedAt().isBefore(min)) min = h.getRecordedAt();
            if (max == null || h.getRecordedAt().isAfter(max)) max = h.getRecordedAt();
        }
        if (min == null || sum <= 0) return 0.0;

        long days = java.time.Duration.between(min.toLocalDate().atStartOfDay(), max.toLocalDate().atStartOfDay()).toDays() + 1;
        if (days < 1) days = 1;
        return (double) sum / days;
    }
}
