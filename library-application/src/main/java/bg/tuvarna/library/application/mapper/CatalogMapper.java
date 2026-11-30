package bg.tuvarna.library.application.mapper;

import bg.tuvarna.library.application.dto.catalog.BookDto;
import bg.tuvarna.library.application.dto.catalog.CopyDto;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

/** Мапване Book/Copy → BookDto/CopyDto. */
public final class CatalogMapper {

    private CatalogMapper() {
    }

    public static CopyDto toDto(Copy copy, boolean onLoan) {
        return new CopyDto(
            copy.getId(),
            copy.getBookId(),
            copy.getInventoryNumber(),
            copy.getState(),
            copy.getCondition(),
            onLoan
        );
    }

    /**
     * @param copies         екземплярите на тази книга
     * @param activeCopyIds  идентификатори на заетите в момента екземпляри
     */
    public static BookDto toDto(Book book, List<Copy> copies, Set<Long> activeCopyIds) {
        List<CopyDto> copyDtos = copies.stream()
            .sorted(Comparator.comparing(Copy::getInventoryNumber))
            .map(c -> toDto(c, activeCopyIds.contains(c.getId())))
            .toList();
        int available = (int) copies.stream()
            .filter(Copy::isLendable)
            .filter(c -> !activeCopyIds.contains(c.getId()))
            .count();
        return new BookDto(
            book.getId(),
            book.getTitle(),
            book.getAuthor(),
            book.getGenre(),
            book.getPublicationYear(),
            book.getDescription(),
            copies.size(),
            available,
            copyDtos
        );
    }
}
