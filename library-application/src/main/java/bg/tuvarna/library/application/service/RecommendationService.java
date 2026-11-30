package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.dto.ai.GenrePrediction;
import bg.tuvarna.library.application.dto.ai.ModelInfoDto;
import bg.tuvarna.library.application.dto.ai.RecommendationDto;
import bg.tuvarna.library.application.dto.ai.RecommendationResultDto;
import bg.tuvarna.library.application.dto.ai.TrainingExample;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.BookRepository;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.application.port.GenreClassifier;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.lending.Loan;
import jakarta.transaction.Transactional;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * AI препоръки за книги.
 * <ol>
 *     <li>Взима се текст за интересите на читателя: въведеното от него или, ако е празно,
 *         заглавията и описанията на заетите от него книги.</li>
 *     <li>Класификаторът (Naive Bayes) предсказва най-вероятния жанр.</li>
 *     <li>Препоръчват се свободни книги от този жанр, които читателят не е чел,
 *         подредени по това колко типични за жанра са според модела.</li>
 * </ol>
 */
@Transactional
public class RecommendationService {

    static final int MAX_RESULTS = 6;
    static final int MAX_QUERY_LENGTH = 500;

    private final GenreClassifier classifier;
    private final BookRepository books;
    private final CopyRepository copies;
    private final LoanRepository loans;
    private final AuditLog audit;

    public RecommendationService(GenreClassifier classifier, BookRepository books, CopyRepository copies,
                                 LoanRepository loans, AuditLog audit) {
        this.classifier = classifier;
        this.books = books;
        this.copies = copies;
        this.loans = loans;
        this.audit = audit;
    }

    public RecommendationResultDto recommend(Actor actor, String query) {
        List<Loan> history = actor.id() == null ? List.of() : loans.findByReader(actor.id());
        Set<Long> readBookIds = copies.findAllById(history.stream().map(Loan::getCopyId).collect(Collectors.toSet()))
            .stream().map(Copy::getBookId).collect(Collectors.toSet());
        List<Book> candidates = availableBooks().stream()
            .filter(b -> !readBookIds.contains(b.getId()))
            .toList();

        String interests = query == null ? "" : query.strip();
        if (interests.length() > MAX_QUERY_LENGTH) {
            interests = interests.substring(0, MAX_QUERY_LENGTH);
        }
        String basedOn = "QUERY";
        if (interests.isEmpty()) {
            basedOn = "HISTORY";
            interests = books.findAllById(readBookIds).stream()
                .map(RecommendationService::textOf)
                .collect(Collectors.joining(" "));
        }
        if (interests.isBlank()) {
            return starterSelection(candidates);
        }

        GenrePrediction prediction = classifier.predict(interests);
        if (!prediction.hasPrediction()) {
            return new RecommendationResultDto(basedOn, null, 0, List.of(), List.of());
        }
        String genre = prediction.genre();
        String why = "Предвиден жанр „" + genre + "“ (" + Math.round(prediction.confidence() * 100)
            + "% увереност). Разпознати думи: " + String.join(", ", prediction.recognizedWords().stream().limit(6).toList());
        List<RecommendationDto> items = candidates.stream()
            .filter(b -> b.getGenre().equalsIgnoreCase(genre))
            .map(b -> new RecommendationDto(b.getId(), b.getTitle(), b.getAuthor(), b.getGenre(),
                round(classifier.predict(textOf(b)).probabilities().getOrDefault(genre, 0.0)), why))
            .sorted(Comparator.comparingDouble(RecommendationDto::score).reversed()
                .thenComparing(RecommendationDto::title))
            .limit(MAX_RESULTS)
            .toList();
        return new RecommendationResultDto(basedOn, genre, round(prediction.confidence()),
            prediction.recognizedWords(), items);
    }

    /** Преобучаване: базовият набор + заглавията и описанията от каталога с техните жанрове. */
    public ModelInfoDto retrain(Actor actor) {
        actor.requireStaff();
        ModelInfoDto info = retrainFromCatalog();
        audit.record(actor.email(), "RETRAIN_MODEL",
            info.trainingExamples() + " examples, accuracy " + info.accuracy());
        return info;
    }

    public ModelInfoDto retrainFromCatalog() {
        List<TrainingExample> fromCatalog = books.findAll().stream()
            .filter(b -> b.getDescription() != null)
            .map(b -> new TrainingExample(textOf(b), b.getGenre()))
            .toList();
        return classifier.train(fromCatalog);
    }

    public ModelInfoDto modelInfo() {
        return classifier.info();
    }

    private RecommendationResultDto starterSelection(List<Book> candidates) {
        String why = "Начална селекция – въведете интереси или заемете книга, за да получите лични препоръки.";
        List<RecommendationDto> items = candidates.stream()
            .sorted(Comparator.comparingInt(Book::getPublicationYear).reversed().thenComparing(Book::getTitle))
            .limit(MAX_RESULTS)
            .map(b -> new RecommendationDto(b.getId(), b.getTitle(), b.getAuthor(), b.getGenre(), 0, why))
            .toList();
        return new RecommendationResultDto("STARTER", null, 0, List.of(), items);
    }

    /** Книги с поне един годен и незает екземпляр. */
    private List<Book> availableBooks() {
        List<Book> all = books.findAll();
        List<Copy> allCopies = copies.findByBookIds(all.stream().map(Book::getId).toList());
        Set<Long> onLoan = loans.findActiveCopyIds(allCopies.stream().map(Copy::getId).toList());
        Set<Long> availableBookIds = allCopies.stream()
            .filter(Copy::isLendable)
            .filter(c -> !onLoan.contains(c.getId()))
            .map(Copy::getBookId)
            .collect(Collectors.toSet());
        return all.stream().filter(b -> availableBookIds.contains(b.getId())).toList();
    }

    private static String textOf(Book book) {
        return book.getTitle() + " " + Objects.toString(book.getDescription(), "");
    }

    private static double round(double value) {
        return Math.round(value * 1000) / 1000.0;
    }
}
