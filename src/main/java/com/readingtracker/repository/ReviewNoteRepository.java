package com.readingtracker.repository;

import com.readingtracker.model.ReviewNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReviewNoteRepository extends JpaRepository<ReviewNote, Long> {
    List<ReviewNote> findByTitleIdOrderByCreatedAtDesc(Long titleId);
    void deleteByTitleId(Long titleId);
}
