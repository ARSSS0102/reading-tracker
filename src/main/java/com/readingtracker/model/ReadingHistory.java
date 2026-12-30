package com.readingtracker.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

/**
 * История изменения прогресса чтения.
 */
@Entity
@Table(name = "reading_history")
public class ReadingHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "title_id", nullable = false)
    private Title title;

    @Column(name = "chapter_number", nullable = false)
    private Integer chapterNumber;

    @Column(name = "chapters_read_delta", nullable = false)
    private Integer chaptersReadDelta;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    public ReadingHistory() {}

    public ReadingHistory(Title title, Integer chapterNumber, Integer chaptersReadDelta) {
        this.title = title;
        this.chapterNumber = chapterNumber;
        this.chaptersReadDelta = chaptersReadDelta;
        this.recordedAt = LocalDateTime.now();
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Title getTitle() { return title; }
    public void setTitle(Title title) { this.title = title; }

    public Integer getChapterNumber() { return chapterNumber; }
    public void setChapterNumber(Integer chapterNumber) { this.chapterNumber = chapterNumber; }

    public Integer getChaptersReadDelta() { return chaptersReadDelta; }
    public void setChaptersReadDelta(Integer chaptersReadDelta) { this.chaptersReadDelta = chaptersReadDelta; }

    public LocalDateTime getRecordedAt() { return recordedAt; }
    public void setRecordedAt(LocalDateTime recordedAt) { this.recordedAt = recordedAt; }
}
