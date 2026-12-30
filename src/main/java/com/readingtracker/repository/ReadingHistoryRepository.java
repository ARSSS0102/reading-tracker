package com.readingtracker.repository;

import com.readingtracker.model.ReadingHistory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReadingHistoryRepository extends JpaRepository<ReadingHistory, Long> {
    List<ReadingHistory> findByTitleIdOrderByRecordedAtDesc(Long titleId);
    void deleteByTitleId(Long titleId);
}
