package bg.tuvarna.library.application.dto.catalog;

import java.util.List;

/** Заглавие с екземплярите му и броя свободни. */
public record BookDto(
    Long id,
    String title,
    String author,
    String genre,
    int publicationYear,
    String description,
    int totalCopies,
    int availableCopies,
    List<CopyDto> copies
) {
}
