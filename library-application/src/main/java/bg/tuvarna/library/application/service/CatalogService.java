package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.NotFoundException;
import bg.tuvarna.library.application.dto.catalog.AddCopyRequest;
import bg.tuvarna.library.application.dto.catalog.BookDto;
import bg.tuvarna.library.application.dto.catalog.BookFilter;
import bg.tuvarna.library.application.dto.catalog.ConditionRequest;
import bg.tuvarna.library.application.dto.catalog.CopyDto;
import bg.tuvarna.library.application.dto.catalog.CreateBookRequest;
import bg.tuvarna.library.application.mapper.CatalogMapper;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.BookRepository;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.common.DomainException;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Use cases за каталога: книги, екземпляри, архивиране, бракуване, справка за книги. */
@Transactional
public class CatalogService {

    private final BookRepository books;
    private final CopyRepository copies;
    private final LoanRepository loans;
    private final AuditLog audit;
    private final Clock clock;

    public CatalogService(BookRepository books, CopyRepository copies, LoanRepository loans, AuditLog audit,
                          Clock clock) {
        this.books = books;
        this.copies = copies;
        this.loans = loans;
        this.audit = audit;
        this.clock = clock;
    }

    /** Добавяне на нова книга (инвентарен номер, заглавие, автор, жанр…) с първия ѝ екземпляр. */
    public BookDto addBook(Actor actor, CreateBookRequest request) {
        actor.requireStaff();
        requireUniqueInventoryNumber(request.inventoryNumber());
        Book book = books.save(Book.create(request.title(), request.author(), request.genre(),
            request.publicationYear(), request.description(), LocalDate.now(clock)));
        Copy copy = copies.save(Copy.create(book.getId(), request.inventoryNumber()));
        audit.record(actor.email(), "ADD_BOOK", book.getTitle() + " / " + copy.getInventoryNumber());
        return CatalogMapper.toDto(book, List.of(copy), Set.of());
    }

    public CopyDto addCopy(Actor actor, Long bookId, AddCopyRequest request) {
        actor.requireStaff();
        Book book = books.findById(bookId).orElseThrow(NotFoundException.of("Книгата"));
        requireUniqueInventoryNumber(request.inventoryNumber());
        Copy copy = copies.save(Copy.create(book.getId(), request.inventoryNumber()));
        audit.record(actor.email(), "ADD_COPY", copy.getInventoryNumber());
        return CatalogMapper.toDto(copy, false);
    }

    /** Архивиране на старо издание – след това се ползва само в читалня. */
    public CopyDto archiveCopy(Actor actor, Long copyId) {
        actor.requireStaff();
        Copy copy = lockCopy(copyId);
        copy.archive(loans.existsActiveForCopy(copyId));
        copies.save(copy);
        audit.record(actor.email(), "ARCHIVE_COPY", copy.getInventoryNumber());
        return CatalogMapper.toDto(copy, false);
    }

    /** Бракуване на повреден екземпляр. */
    public CopyDto discardCopy(Actor actor, Long copyId) {
        actor.requireStaff();
        Copy copy = lockCopy(copyId);
        copy.discard(loans.existsActiveForCopy(copyId));
        copies.save(copy);
        audit.record(actor.email(), "DISCARD_COPY", copy.getInventoryNumber());
        return CatalogMapper.toDto(copy, false);
    }

    /** Промяна на физическото състояние при преглед (напр. установена повреда). */
    public CopyDto updateCondition(Actor actor, Long copyId, ConditionRequest request) {
        actor.requireStaff();
        Copy copy = lockCopy(copyId);
        boolean onLoan = loans.existsActiveForCopy(copyId);
        if (onLoan) {
            throw new DomainException("Състоянието на зает екземпляр се отбелязва при връщането му.");
        }
        copy.updateCondition(request.condition());
        copies.save(copy);
        audit.record(actor.email(), "COPY_CONDITION_" + request.condition(), copy.getInventoryNumber());
        return CatalogMapper.toDto(copy, false);
    }

    /** Справка за книги: информация и състояние на всеки екземпляр. */
    public List<BookDto> search(BookFilter filter) {
        List<Book> found = books.search(filter == null ? BookFilter.all() : filter);
        return toDtos(found);
    }

    public BookDto get(Long bookId) {
        Book book = books.findById(bookId).orElseThrow(NotFoundException.of("Книгата"));
        return toDtos(List.of(book)).getFirst();
    }

    public List<String> genres() {
        return books.findAll().stream()
            .map(Book::getGenre)
            .distinct()
            .sorted(Comparator.comparing(g -> g.toLowerCase(Locale.ROOT)))
            .toList();
    }

    private List<BookDto> toDtos(List<Book> found) {
        if (found.isEmpty()) {
            return List.of();
        }
        List<Copy> allCopies = copies.findByBookIds(found.stream().map(Book::getId).toList());
        Map<Long, List<Copy>> copiesByBook = allCopies.stream().collect(Collectors.groupingBy(Copy::getBookId));
        Set<Long> active = loans.findActiveCopyIds(allCopies.stream().map(Copy::getId).toList());
        return found.stream()
            .map(b -> CatalogMapper.toDto(b, copiesByBook.getOrDefault(b.getId(), List.of()), active))
            .toList();
    }

    private Copy lockCopy(Long copyId) {
        return copies.findByIdForUpdate(copyId).orElseThrow(NotFoundException.of("Екземплярът"));
    }

    private void requireUniqueInventoryNumber(String inventoryNumber) {
        if (inventoryNumber != null && copies.existsByInventoryNumber(inventoryNumber.trim().toUpperCase(Locale.ROOT))) {
            throw new DomainException("Инвентарният номер вече съществува.");
        }
    }
}
