package com.readingtracker.controller;

import com.readingtracker.model.Title;
import com.readingtracker.service.TitleService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/titles")
public class TitleController {

    private final TitleService titleService;

    public TitleController(TitleService titleService) {
        this.titleService = titleService;
    }

    @GetMapping
    public List<Title> getAll(@RequestParam(required = false) Title.ReadingStatus status) {
        if (status != null) {
            return titleService.getTitlesByStatus(status);
        }
        return titleService.getAllTitles();
    }

    @GetMapping("/{id}")
    public ResponseEntity<Title> getById(@PathVariable Long id) {
        return titleService.getTitleById(id)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping
    public ResponseEntity<Title> create(@Valid @RequestBody Title title) {
        Title created = titleService.createTitle(title);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Title> update(@PathVariable Long id, @Valid @RequestBody Title title) {
        return ResponseEntity.ok(titleService.updateTitle(id, title));
    }

    @PatchMapping("/{id}/progress")
    public ResponseEntity<Title> updateProgress(
            @PathVariable Long id,
            @RequestBody Map<String, Object> body) {

        Integer volume = body.containsKey("volume") && body.get("volume") != null ? ((Number) body.get("volume")).intValue() : null;
        Integer chapter = body.containsKey("chapter") && body.get("chapter") != null ? ((Number) body.get("chapter")).intValue() : null;
        
        Title.ReadingStatus status = null;
        if (body.containsKey("status") && body.get("status") != null) {
            status = Title.ReadingStatus.valueOf(body.get("status").toString());
        }

        return ResponseEntity.ok(titleService.updateProgress(id, volume, chapter, status));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        titleService.deleteTitle(id);
        return ResponseEntity.noContent().build();
    }
}
