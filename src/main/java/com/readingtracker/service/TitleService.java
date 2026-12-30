package com.readingtracker.service;

import com.readingtracker.model.ReadingHistory;
import com.readingtracker.model.Title;
import com.readingtracker.repository.ReadingHistoryRepository;
import com.readingtracker.repository.TitleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class TitleService {

    private final TitleRepository titleRepository;
    private final ReadingHistoryRepository historyRepository;

    public TitleService(TitleRepository titleRepository, ReadingHistoryRepository historyRepository) {
        this.titleRepository = titleRepository;
        this.historyRepository = historyRepository;
    }

    public List<Title> getAllTitles() {
        return titleRepository.findAll();
    }

    public List<Title> getTitlesByStatus(Title.ReadingStatus status) {
        return titleRepository.findByStatus(status);
    }

    public Optional<Title> getTitleById(Long id) {
        return titleRepository.findById(id);
    }

    @Transactional
    public Title createTitle(Title title) {
        return titleRepository.save(title);
    }

    @Transactional
    public Title updateTitle(Long id, Title details) {
        Title title = titleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Тайтл с ID " + id + " не найден"));

        title.setName(details.getName());
        title.setAuthor(details.getAuthor());
        title.setType(details.getType());
        title.setGenre(details.getGenre());
        title.setSourceUrl(details.getSourceUrl());
        title.setTotalChapters(details.getTotalChapters());
        title.setRating(details.getRating());

        if (details.getStatus() != null) {
            title.setStatus(details.getStatus());
        }

        return titleRepository.save(title);
    }

    @Transactional
    public Title updateProgress(Long id, Integer currentVolume, Integer currentChapter, Title.ReadingStatus status) {
        Title title = titleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Тайтл с ID " + id + " не найден"));

        int oldChapter = title.getCurrentChapter() != null ? title.getCurrentChapter() : 0;
        int newChapter = currentChapter != null ? currentChapter : oldChapter;
        int delta = newChapter - oldChapter;

        title.setCurrentVolume(currentVolume != null ? currentVolume : title.getCurrentVolume());
        title.setCurrentChapter(newChapter);

        if (status != null) {
            title.setStatus(status);
        } else if (title.getTotalChapters() > 0 && newChapter >= title.getTotalChapters()) {
            title.setStatus(Title.ReadingStatus.COMPLETED);
        }

        Title saved = titleRepository.save(title);

        if (delta != 0) {
            ReadingHistory history = new ReadingHistory(saved, newChapter, delta);
            historyRepository.save(history);
        }

        return saved;
    }

    @Transactional
    public void deleteTitle(Long id) {
        titleRepository.deleteById(id);
    }
}
