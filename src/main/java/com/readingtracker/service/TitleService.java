package com.readingtracker.service;

import com.readingtracker.model.ReadingHistory;
import com.readingtracker.model.ReviewNote;
import com.readingtracker.model.Title;
import com.readingtracker.repository.ReadingHistoryRepository;
import com.readingtracker.repository.ReviewNoteRepository;
import com.readingtracker.repository.TitleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
public class TitleService {

    private final TitleRepository titleRepository;
    private final ReadingHistoryRepository historyRepository;
    private final ReviewNoteRepository reviewNoteRepository;

    public TitleService(TitleRepository titleRepository,
                        ReadingHistoryRepository historyRepository,
                        ReviewNoteRepository reviewNoteRepository) {
        this.titleRepository = titleRepository;
        this.historyRepository = historyRepository;
        this.reviewNoteRepository = reviewNoteRepository;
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
        title.setCoverUrl(details.getCoverUrl());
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

    /**
     * Быстрое увеличение прогресса на указанное число глав (по умолчанию +1).
     */
    @Transactional
    public Title incrementChapter(Long id, int delta) {
        Title title = titleRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Тайтл с ID " + id + " не найден"));

        int current = title.getCurrentChapter() != null ? title.getCurrentChapter() : 0;
        int next = Math.max(0, current + delta);
        return updateProgress(id, title.getCurrentVolume(), next, null);
    }

    public List<ReadingHistory> getHistory(Long titleId) {
        return historyRepository.findByTitleIdOrderByRecordedAtDesc(titleId);
    }

    public List<ReviewNote> getNotes(Long titleId) {
        return reviewNoteRepository.findByTitleIdOrderByCreatedAtDesc(titleId);
    }

    @Transactional
    public ReviewNote addNote(Long titleId, String content) {
        Title title = titleRepository.findById(titleId)
                .orElseThrow(() -> new IllegalArgumentException("Тайтл с ID " + titleId + " не найден"));
        return reviewNoteRepository.save(new ReviewNote(title, content));
    }

    @Transactional
    public void deleteNote(Long noteId) {
        reviewNoteRepository.deleteById(noteId);
    }

    @Transactional
    public void deleteTitle(Long id) {
        historyRepository.deleteByTitleId(id);
        reviewNoteRepository.deleteByTitleId(id);
        titleRepository.deleteById(id);
    }
}
