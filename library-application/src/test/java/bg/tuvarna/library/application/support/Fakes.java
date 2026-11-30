package bg.tuvarna.library.application.support;

import bg.tuvarna.library.application.dto.account.AccountFilter;
import bg.tuvarna.library.application.dto.ai.GenrePrediction;
import bg.tuvarna.library.application.dto.ai.ModelInfoDto;
import bg.tuvarna.library.application.dto.ai.TrainingExample;
import bg.tuvarna.library.application.dto.catalog.BookFilter;
import bg.tuvarna.library.application.dto.lending.LoanFilter;
import bg.tuvarna.library.application.dto.report.ArchiveCandidateDto;
import bg.tuvarna.library.application.dto.report.AuditEntryDto;
import bg.tuvarna.library.application.dto.report.InventorySummaryDto;
import bg.tuvarna.library.application.dto.report.OverdueLoanDto;
import bg.tuvarna.library.application.dto.report.ReaderRatingDto;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.BookRepository;
import bg.tuvarna.library.application.port.CopyRepository;
import bg.tuvarna.library.application.port.GenreClassifier;
import bg.tuvarna.library.application.port.LoanRepository;
import bg.tuvarna.library.application.port.NotificationRepository;
import bg.tuvarna.library.application.port.PasswordHasher;
import bg.tuvarna.library.application.port.RegistrationRepository;
import bg.tuvarna.library.application.port.ReportQueries;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.catalog.CopyState;
import bg.tuvarna.library.domain.lending.LoanMode;
import bg.tuvarna.library.domain.lending.Loan;
import bg.tuvarna.library.domain.notification.Notification;
import bg.tuvarna.library.domain.registration.Registration;
import bg.tuvarna.library.domain.registration.RegistrationStatus;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * In-memory реализации на портовете. Позволяват функционалните тестове на use case-ите
 * да вървят без база данни – това е едно от предимствата на Clean Architecture.
 */
public final class Fakes {

    private Fakes() {
    }

    private abstract static class Store<T> {
        final Map<Long, T> items = new LinkedHashMap<>();
        final AtomicLong sequence = new AtomicLong();

        abstract Long idOf(T item);

        abstract void assign(T item, Long id);

        T put(T item) {
            if (idOf(item) == null) {
                assign(item, sequence.incrementAndGet());
            }
            items.put(idOf(item), item);
            return item;
        }

        Optional<T> get(Long id) {
            return Optional.ofNullable(items.get(id));
        }

        List<T> byIds(Collection<Long> ids) {
            return ids.stream().map(items::get).filter(java.util.Objects::nonNull).toList();
        }
    }

    public static class Accounts extends Store<Account> implements AccountRepository {
        Long idOf(Account a) { return a.getId(); }
        void assign(Account a, Long id) { a.assignId(id); }
        public Account save(Account a) { return put(a); }
        public Optional<Account> findById(Long id) { return get(id); }
        public Optional<Account> findByIdForUpdate(Long id) { return get(id); }
        public Optional<Account> findByEmail(String e) {
            return items.values().stream().filter(a -> a.getEmail().equalsIgnoreCase(e)).findFirst();
        }
        public boolean existsByEmail(String e) { return findByEmail(e).isPresent(); }
        public List<Account> search(AccountFilter f) {
            return items.values().stream()
                .filter(a -> f.role() == null || a.getRole() == f.role())
                .filter(a -> f.active() == null || a.isActive() == f.active())
                .toList();
        }
        public List<Account> findAllById(Collection<Long> ids) { return byIds(ids); }
        public List<Account> findActiveStaff() {
            return items.values().stream().filter(a -> a.isStaff() && a.isActive()).toList();
        }
        public long count() { return items.size(); }
    }

    public static class Books extends Store<Book> implements BookRepository {
        Long idOf(Book b) { return b.getId(); }
        void assign(Book b, Long id) { b.assignId(id); }
        public Book save(Book b) { return put(b); }
        public Optional<Book> findById(Long id) { return get(id); }
        public List<Book> search(BookFilter f) {
            return items.values().stream()
                .filter(b -> f.query() == null || b.getTitle().toLowerCase(Locale.ROOT)
                    .contains(f.query().toLowerCase(Locale.ROOT)))
                .filter(b -> f.genre() == null || b.getGenre().equalsIgnoreCase(f.genre()))
                .toList();
        }
        public List<Book> findAllById(Collection<Long> ids) { return byIds(ids); }
        public List<Book> findAll() { return List.copyOf(items.values()); }
        public long count() { return items.size(); }
    }

    public static class Copies extends Store<Copy> implements CopyRepository {
        Long idOf(Copy c) { return c.getId(); }
        void assign(Copy c, Long id) { c.assignId(id); }
        public Copy save(Copy c) { return put(c); }
        public Optional<Copy> findById(Long id) { return get(id); }
        public Optional<Copy> findByIdForUpdate(Long id) { return get(id); }
        public Optional<Copy> findByInventoryNumberForUpdate(String n) {
            return items.values().stream().filter(c -> c.getInventoryNumber().equalsIgnoreCase(n)).findFirst();
        }
        public boolean existsByInventoryNumber(String n) { return findByInventoryNumberForUpdate(n).isPresent(); }
        public List<Copy> findByBookIds(Collection<Long> ids) {
            return items.values().stream().filter(c -> ids.contains(c.getBookId())).toList();
        }
        public List<Copy> findAllById(Collection<Long> ids) { return byIds(ids); }
    }

    public static class Loans extends Store<Loan> implements LoanRepository {
        Long idOf(Loan l) { return l.getId(); }
        void assign(Loan l, Long id) { l.assignId(id); }
        public Loan save(Loan l) { return put(l); }
        public Optional<Loan> findById(Long id) { return get(id); }
        public Optional<Loan> findByIdForUpdate(Long id) { return get(id); }
        public boolean existsActiveForCopy(Long copyId) {
            return items.values().stream().anyMatch(l -> l.isActive() && l.getCopyId().equals(copyId));
        }
        public Set<Long> findActiveCopyIds(Collection<Long> copyIds) {
            return items.values().stream().filter(Loan::isActive).map(Loan::getCopyId)
                .filter(copyIds::contains).collect(Collectors.toSet());
        }
        public boolean hasActiveLoans(Long readerId) {
            return findByReader(readerId).stream().anyMatch(Loan::isActive);
        }
        public boolean hasOverdueLoans(Long readerId, LocalDate today) {
            return findByReader(readerId).stream().anyMatch(l -> l.isOverdue(today));
        }
        public long countActiveHomeLoans(Long readerId) {
            return findByReader(readerId).stream().filter(l -> l.isActive() && l.getMode() == LoanMode.HOME).count();
        }
        public List<Loan> search(LoanFilter f, LocalDate today) {
            return items.values().stream()
                .filter(l -> f.readerId() == null || l.getReaderId().equals(f.readerId()))
                .filter(l -> !f.activeOnly() || l.isActive())
                .filter(l -> !f.overdueOnly() || l.isOverdue(today))
                .toList();
        }
        public List<Loan> findByReader(Long readerId) {
            return items.values().stream().filter(l -> l.getReaderId().equals(readerId)).toList();
        }
    }

    public static class Registrations extends Store<Registration> implements RegistrationRepository {
        Long idOf(Registration r) { return r.getId(); }
        void assign(Registration r, Long id) { r.assignId(id); }
        public Registration save(Registration r) { return put(r); }
        public Optional<Registration> findByIdForUpdate(Long id) { return get(id); }
        public boolean existsPendingByEmail(String e) {
            return items.values().stream()
                .anyMatch(r -> r.getStatus() == RegistrationStatus.PENDING && r.getEmail().equalsIgnoreCase(e));
        }
        public List<Registration> search(RegistrationStatus s) {
            return items.values().stream().filter(r -> s == null || r.getStatus() == s)
                .sorted(Comparator.comparing(Registration::getSubmittedAt).reversed()).toList();
        }
    }

    public static class Notifications extends Store<Notification> implements NotificationRepository {
        Long idOf(Notification n) { return n.getId(); }
        void assign(Notification n, Long id) { n.assignId(id); }
        public Notification save(Notification n) { return put(n); }
        public Optional<Notification> findById(Long id) { return get(id); }
        public boolean exists(Long recipientId, String key) {
            return items.values().stream()
                .anyMatch(n -> n.getRecipientId().equals(recipientId) && n.getEventKey().equals(key));
        }
        public List<Notification> findByRecipient(Long recipientId) {
            return items.values().stream().filter(n -> n.getRecipientId().equals(recipientId)).toList();
        }
    }

    public static class Audit implements AuditLog {
        public final List<AuditEntryDto> entries = new ArrayList<>();
        public void record(String actor, String action, String target) {
            entries.add(new AuditEntryDto((long) entries.size() + 1, actor, action, target, LocalDateTime.now()));
        }
        public List<AuditEntryDto> latest(int limit) { return entries.stream().limit(limit).toList(); }
        public boolean has(String action) { return entries.stream().anyMatch(e -> e.action().equals(action)); }
    }

    /** „Хешира“ като добавя префикс – достатъчно за тестове. */
    public static class Hasher implements PasswordHasher {
        public String hash(String raw) { return "hashed:" + raw; }
    }

    /** Справки, изчислени от in-memory данните (в реалната система са SQL изгледи/процедури). */
    public static class Reports implements ReportQueries {
        private final Accounts accounts;
        private final Books books;
        private final Copies copies;
        private final Loans loans;

        public Reports(Accounts accounts, Books books, Copies copies, Loans loans) {
            this.accounts = accounts;
            this.books = books;
            this.copies = copies;
            this.loans = loans;
        }

        public List<ReaderRatingDto> readerRatings() { return List.of(); }

        public List<OverdueLoanDto> overdueLoans(LocalDate asOf) {
            return loans.items.values().stream().filter(l -> l.isOverdue(asOf)).map(l -> {
                Copy c = copies.items.get(l.getCopyId());
                return new OverdueLoanDto(l.getId(), l.getReaderId(), accounts.items.get(l.getReaderId()).getFullName(),
                    books.items.get(c.getBookId()).getTitle(), c.getInventoryNumber(), l.getDueDate(),
                    (int) ChronoUnit.DAYS.between(l.getDueDate(), asOf));
            }).toList();
        }

        public List<ArchiveCandidateDto> archiveCandidates(LocalDate asOf, int years) {
            return copies.items.values().stream()
                .filter(c -> c.getState() == CopyState.AVAILABLE)
                .filter(c -> books.items.get(c.getBookId()).isOldEdition(asOf, years))
                .map(c -> new ArchiveCandidateDto(c.getId(), c.getInventoryNumber(),
                    books.items.get(c.getBookId()).getTitle(), books.items.get(c.getBookId()).getPublicationYear()))
                .toList();
        }

        public InventorySummaryDto inventorySummary() { return new InventorySummaryDto(0, 0, 0, 0, 0, 0, 0); }
    }

    /** Прост класификатор по ключови думи – за да се тества логиката на препоръките, не самият модел. */
    public static class KeywordClassifier implements GenreClassifier {
        private final Map<String, String> keywordToGenre;

        public KeywordClassifier(Map<String, String> keywordToGenre) {
            this.keywordToGenre = keywordToGenre;
        }

        public ModelInfoDto train(List<TrainingExample> extra) { return info(); }

        public GenrePrediction predict(String text) {
            String lower = text.toLowerCase(Locale.ROOT);
            List<String> words = keywordToGenre.keySet().stream().filter(lower::contains).toList();
            if (words.isEmpty()) {
                return new GenrePrediction(null, 0, List.of(), Map.of());
            }
            String genre = keywordToGenre.get(words.getFirst());
            return new GenrePrediction(genre, 0.9, words, Map.of(genre, 0.9));
        }

        public ModelInfoDto info() {
            return new ModelInfoDto("keywords", LocalDateTime.now(), 0, 0, keywordToGenre.size(),
                List.copyOf(Set.copyOf(keywordToGenre.values())), 1, 1);
        }
    }
}
