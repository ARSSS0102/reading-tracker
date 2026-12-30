package com.readingtracker.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;

/**
 * Сущность произведения (веб-новелла или манга).
 */
@Entity
@Table(name = "titles")
public class Title {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Название обязательно для заполнения")
    @Column(nullable = false)
    private String name;

    private String author;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ContentType type = ContentType.MANGA;

    private String genre;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(name = "cover_url", length = 500)
    private String coverUrl;

    @Column(name = "total_chapters")
    private Integer totalChapters = 0;

    @Column(name = "current_volume")
    private Integer currentVolume = 1;

    @Column(name = "current_chapter")
    private Integer currentChapter = 0;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ReadingStatus status = ReadingStatus.READING;

    private Integer rating = 0;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public enum ContentType {
        MANGA, NOVEL, MANHWA, MANHUA
    }

    public enum ReadingStatus {
        READING, COMPLETED, ON_HOLD, DROPPED, PLAN_TO_READ
    }

    @PrePersist
    protected void onCreate() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public Title() {}

    public Title(String name, String author, ContentType type, String genre, String sourceUrl, Integer totalChapters) {
        this.name = name;
        this.author = author;
        this.type = type != null ? type : ContentType.MANGA;
        this.genre = genre;
        this.sourceUrl = sourceUrl;
        this.totalChapters = totalChapters != null ? totalChapters : 0;
    }

    public Double getProgressPercentage() {
        if (totalChapters == null || totalChapters <= 0) {
            return 0.0;
        }
        double percentage = ((double) (currentChapter != null ? currentChapter : 0) / totalChapters) * 100.0;
        return Math.min(100.0, Math.round(percentage * 10.0) / 10.0);
    }

    // Getters and Setters
    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getAuthor() { return author; }
    public void setAuthor(String author) { this.author = author; }

    public ContentType getType() { return type; }
    public void setType(ContentType type) { this.type = type; }

    public String getGenre() { return genre; }
    public void setGenre(String genre) { this.genre = genre; }

    public String getSourceUrl() { return sourceUrl; }
    public void setSourceUrl(String sourceUrl) { this.sourceUrl = sourceUrl; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }

    public Integer getTotalChapters() { return totalChapters; }
    public void setTotalChapters(Integer totalChapters) { this.totalChapters = totalChapters; }

    public Integer getCurrentVolume() { return currentVolume; }
    public void setCurrentVolume(Integer currentVolume) { this.currentVolume = currentVolume; }

    public Integer getCurrentChapter() { return currentChapter; }
    public void setCurrentChapter(Integer currentChapter) { this.currentChapter = currentChapter; }

    public ReadingStatus getStatus() { return status; }
    public void setStatus(ReadingStatus status) { this.status = status; }

    public Integer getRating() { return rating; }
    public void setRating(Integer rating) { this.rating = rating; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
}
