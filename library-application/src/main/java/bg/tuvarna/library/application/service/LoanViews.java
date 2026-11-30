package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.dto.lending.LoanDto;
import bg.tuvarna.library.application.mapper.LoanMapper;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.application.port.BookRepository;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.lending.Loan;
import java.time.Clock;
import java.time.LocalDate;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Сглобява LoanDto от списък заемания. Свързаните екземпляри, книги и профили
 * се зареждат на групи (по една заявка), а не поотделно за всяко заемане.
 */
public class LoanViews {

    private final CopyRepository copies;
    private final BookRepository books;
    private final AccountRepository accounts;
    private final Clock clock;

    public LoanViews(CopyRepository copies, BookRepository books, AccountRepository accounts, Clock clock) {
        this.copies = copies;
        this.books = books;
        this.accounts = accounts;
        this.clock = clock;
    }

    public LoanDto toDto(Loan loan) {
        return toDtos(List.of(loan)).getFirst();
    }

    public List<LoanDto> toDtos(List<Loan> loans) {
        if (loans.isEmpty()) {
            return List.of();
        }
        Map<Long, Copy> copyById = copies.findAllById(loans.stream().map(Loan::getCopyId).collect(Collectors.toSet()))
            .stream().collect(Collectors.toMap(Copy::getId, Function.identity()));
        Map<Long, Book> bookById = books.findAllById(
                copyById.values().stream().map(Copy::getBookId).collect(Collectors.toSet()))
            .stream().collect(Collectors.toMap(Book::getId, Function.identity()));
        Set<Long> accountIds = new HashSet<>();
        loans.forEach(l -> {
            accountIds.add(l.getReaderId());
            accountIds.add(l.getOperatorId());
        });
        Map<Long, Account> accountById = accounts.findAllById(accountIds).stream()
            .collect(Collectors.toMap(Account::getId, Function.identity()));

        LocalDate today = LocalDate.now(clock);
        return loans.stream()
            .map(loan -> {
                Copy copy = copyById.get(loan.getCopyId());
                Book book = copy == null ? null : bookById.get(copy.getBookId());
                return LoanMapper.toDto(loan, copy, book, accountById.get(loan.getReaderId()),
                    accountById.get(loan.getOperatorId()), today);
            })
            .toList();
    }
}
