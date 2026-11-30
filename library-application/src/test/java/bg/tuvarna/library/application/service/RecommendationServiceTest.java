package bg.tuvarna.library.application.service;

import static org.assertj.core.api.Assertions.assertThat;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.ai.RecommendationDto;
import bg.tuvarna.library.application.dto.ai.RecommendationResultDto;
import bg.tuvarna.library.application.dto.lending.BorrowRequest;
import bg.tuvarna.library.application.support.TestLibrary;
import bg.tuvarna.library.domain.lending.LoanMode;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Логиката около AI модела: какво се препоръчва и какво се изключва. */
class RecommendationServiceTest {

    private TestLibrary lib;
    private Actor reader;

    @BeforeEach
    void setUp() {
        lib = new TestLibrary();
        reader = lib.newReader("Мария", "maria@lib.bg");
        lib.newBook("INV-001", "Хрониките на Нарния", "Фентъзи", 1950, "Деца откриват магия в гардероба");
        lib.newBook("INV-002", "Магьосникът от Земмор", "Фентъзи", 1968, "Училище за магия");
        lib.newBook("INV-003", "Дюн", "Научна фантастика", 1965, "Пясъчна планета в далечния космос");
        lib.newBook("INV-004", "Гордост и предразсъдъци", "Роман", 1813, "История за любов");
    }

    @Test
    void queryPredictsGenreAndRecommendsOnlyThatGenre() {
        RecommendationResultDto result = lib.recommendationService.recommend(reader, "Обичам истории с магия");

        assertThat(result.basedOn()).isEqualTo("QUERY");
        assertThat(result.predictedGenre()).isEqualTo("Фентъзи");
        assertThat(result.items()).extracting(RecommendationDto::genre).containsOnly("Фентъзи");
        assertThat(result.items()).hasSize(2);
    }

    @Test
    void historyIsUsedWhenQueryIsEmptyAndReadBooksAreExcluded() {
        lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-001", reader.id(), LoanMode.READING_ROOM));

        RecommendationResultDto result = lib.recommendationService.recommend(reader, "");

        assertThat(result.basedOn()).isEqualTo("HISTORY");
        assertThat(result.predictedGenre()).isEqualTo("Фентъзи");
        assertThat(result.items()).extracting(RecommendationDto::title).containsExactly("Магьосникът от Земмор");
    }

    @Test
    void booksOnLoanAreNotRecommended() {
        Actor other = lib.newReader("Петър", "petar@lib.bg");
        lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-002", other.id(), LoanMode.HOME));

        RecommendationResultDto result = lib.recommendationService.recommend(reader, "магия");

        assertThat(result.items()).extracting(RecommendationDto::title).containsExactly("Хрониките на Нарния");
    }

    @Test
    void newReaderWithoutQueryGetsStarterSelection() {
        RecommendationResultDto result = lib.recommendationService.recommend(reader, null);

        assertThat(result.basedOn()).isEqualTo("STARTER");
        assertThat(result.predictedGenre()).isNull();
        assertThat(result.items()).hasSize(4);
    }

    @Test
    void unknownWordsGiveNoPrediction() {
        RecommendationResultDto result = lib.recommendationService.recommend(reader, "xyz qwerty");

        assertThat(result.predictedGenre()).isNull();
        assertThat(result.items()).isEmpty();
    }
}
