package com.readingtracker.repository;

import com.readingtracker.model.Title;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TitleRepository extends JpaRepository<Title, Long> {
    List<Title> findByStatus(Title.ReadingStatus status);
    List<Title> findByType(Title.ContentType type);
}
