package com.readingtracker.config;

import com.readingtracker.model.ReadingHistory;
import com.readingtracker.model.ReviewNote;
import com.readingtracker.model.Title;
import com.readingtracker.repository.ReadingHistoryRepository;
import com.readingtracker.repository.ReviewNoteRepository;
import com.readingtracker.repository.TitleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * Наполняет пустую базу демонстрационными данными при первом запуске.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    private final TitleRepository titleRepository;
    private final ReadingHistoryRepository historyRepository;
    private final ReviewNoteRepository noteRepository;

    public DataInitializer(TitleRepository titleRepository,
                           ReadingHistoryRepository historyRepository,
                           ReviewNoteRepository noteRepository) {
        this.titleRepository = titleRepository;
        this.historyRepository = historyRepository;
        this.noteRepository = noteRepository;
    }

    /**
     * Обложки демонстрационных тайтлов (SVG-файлы в static/images/covers).
     */
    private static final Map<String, String> DEMO_COVERS = Map.of(
            "Поднятие уровня в одиночку", "/images/covers/cover-1.svg",
            "Башня Бога", "/images/covers/cover-2.svg",
            "Overlord", "/images/covers/cover-3.svg",
            "Магическая битва", "/images/covers/cover-4.svg",
            "Начало после конца", "/images/covers/cover-5.svg",
            "Бродяга", "/images/covers/cover-6.svg"
    );

    @Override
    public void run(String... args) {
        if (titleRepository.count() == 0) {
            seedDemoData();
        }
        assignDemoCovers();
    }

    /**
     * Проставляет обложки демо-тайтлам, у которых обложка ещё не указана
     * (в том числе для базы, созданной до появления обложек).
     */
    private void assignDemoCovers() {
        for (Title title : titleRepository.findAll()) {
            if (title.getCoverUrl() == null || title.getCoverUrl().isBlank()) {
                String cover = DEMO_COVERS.get(title.getName());
                if (cover != null) {
                    title.setCoverUrl(cover);
                    titleRepository.save(title);
                }
            }
        }
    }

    private void seedDemoData() {
        Title solo = new Title("Поднятие уровня в одиночку", "Чхугон", Title.ContentType.MANHWA, "Экшен", "https://example.com/solo-leveling", 200);
        solo.setCurrentChapter(135);
        solo.setCurrentVolume(1);
        solo.setStatus(Title.ReadingStatus.READING);
        solo.setRating(9);
        solo.setCoverUrl("/images/covers/cover-1.svg");
        titleRepository.save(solo);

        Title tower = new Title("Башня Бога", "SIU", Title.ContentType.MANHWA, "Фэнтези", "https://example.com/tower-of-god", 650);
        tower.setCurrentChapter(420);
        tower.setStatus(Title.ReadingStatus.READING);
        tower.setRating(10);
        tower.setCoverUrl("/images/covers/cover-2.svg");
        titleRepository.save(tower);

        Title overlord = new Title("Overlord", "Куганэ Маруяма", Title.ContentType.NOVEL, "Исекай", "https://example.com/overlord", 150);
        overlord.setCurrentChapter(150);
        overlord.setStatus(Title.ReadingStatus.COMPLETED);
        overlord.setRating(10);
        overlord.setCoverUrl("/images/covers/cover-3.svg");
        titleRepository.save(overlord);

        Title mushoku = new Title("Магическая битва", "Гэгэ Акутами", Title.ContentType.MANGA, "Экшен", "https://example.com/jujutsu-kaisen", 270);
        mushoku.setCurrentChapter(90);
        mushoku.setStatus(Title.ReadingStatus.ON_HOLD);
        mushoku.setRating(8);
        mushoku.setCoverUrl("/images/covers/cover-4.svg");
        titleRepository.save(mushoku);

        Title tbate = new Title("Начало после конца", "TurtleMe", Title.ContentType.NOVEL, "Фэнтези", "https://example.com/tbate", 500);
        tbate.setCurrentChapter(60);
        tbate.setStatus(Title.ReadingStatus.READING);
        tbate.setRating(9);
        tbate.setCoverUrl("/images/covers/cover-5.svg");
        titleRepository.save(tbate);

        Title dropped = new Title("Бродяга", "Кэнта Синдо", Title.ContentType.MANGA, "Сёнэн", "https://example.com/vagabond", 327);
        dropped.setCurrentChapter(25);
        dropped.setStatus(Title.ReadingStatus.DROPPED);
        dropped.setRating(7);
        dropped.setCoverUrl("/images/covers/cover-6.svg");
        titleRepository.save(dropped);

        LocalDateTime now = LocalDateTime.now();
        List<Title> all = List.of(solo, tower, overlord, mushoku, tbate, dropped);

        addHistory(all.get(0), 50, 15, now.minusDays(140));
        addHistory(all.get(1), 100, 20, now.minusDays(130));
        addHistory(all.get(2), 150, 40, now.minusDays(110));
        addHistory(all.get(0), 90, 12, now.minusDays(80));
        addHistory(all.get(3), 90, 18, now.minusDays(60));
        addHistory(all.get(1), 250, 25, now.minusDays(45));
        addHistory(all.get(4), 60, 14, now.minusDays(30));
        addHistory(all.get(0), 120, 10, now.minusDays(20));
        addHistory(all.get(1), 380, 20, now.minusDays(12));
        addHistory(all.get(5), 25, 8, now.minusDays(8));
        addHistory(all.get(0), 135, 8, now.minusDays(3));
        addHistory(all.get(1), 420, 12, now.minusDays(1));

        noteRepository.save(new ReviewNote(solo, "Отличный экшен и динамичный сюжет, особенно арка с муравьями."));
        noteRepository.save(new ReviewNote(tower, "Очень длинная история, но атмосфера и персонажи на высоте."));
        noteRepository.save(new ReviewNote(overlord, "Одна из лучших новелл в жанре исекай."));
    }

    private void addHistory(Title title, int chapter, int delta, LocalDateTime when) {
        ReadingHistory h = new ReadingHistory(title, chapter, delta);
        h.setRecordedAt(when);
        historyRepository.save(h);
    }
}
