package bg.tuvarna.library.domain.catalog;

import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.common.Guard;
import java.time.LocalDate;

/** Заглавие в каталога. Физическите бройки са {@link Copy}. */
public class Book {

    public static final int MIN_YEAR = 1450;

    private Long id;
    private final String title;
    private final String author;
    private final String genre;
    private final int publicationYear;
    private final String description;

    private Book(Long id, String title, String author, String genre, int publicationYear, String description) {
        this.id = id;
        this.title = title;
        this.author = author;
        this.genre = genre;
        this.publicationYear = publicationYear;
        this.description = description;
    }

    public static Book create(String title, String author, String genre, int publicationYear,
                              String description, LocalDate today) {
        if (publicationYear < MIN_YEAR || publicationYear > today.getYear()) {
            throw new DomainException(
                "Годината на издаване трябва да е между " + MIN_YEAR + " и " + today.getYear() + ".");
        }
        return new Book(
            null,
            Guard.requireText(title, "Заглавие", 300),
            Guard.requireText(author, "Автор", 200),
            Guard.requireText(genre, "Жанр", 100),
            publicationYear,
            Guard.optionalText(description, "Описание", 4000)
        );
    }

    public static Book restore(Long id, String title, String author, String genre, int publicationYear,
                               String description) {
        return new Book(id, title, author, genre, publicationYear, description);
    }

    /** Старо издание – кандидат за архивиране (ползване само в читалня). */
    public boolean isOldEdition(LocalDate today, int archiveAfterYears) {
        return today.getYear() - publicationYear >= archiveAfterYears;
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getAuthor() {
        return author;
    }

    public String getGenre() {
        return genre;
    }

    public int getPublicationYear() {
        return publicationYear;
    }

    public String getDescription() {
        return description;
    }
}
