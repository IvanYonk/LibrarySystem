package bg.tuvarna.library.infrastructure.persistence.mapper;

import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.catalog.Book;
import bg.tuvarna.library.domain.catalog.Copy;
import bg.tuvarna.library.domain.lending.Loan;
import bg.tuvarna.library.domain.notification.Notification;
import bg.tuvarna.library.domain.registration.Registration;
import bg.tuvarna.library.infrastructure.persistence.entity.AccountEntity;
import bg.tuvarna.library.infrastructure.persistence.entity.BookEntity;
import bg.tuvarna.library.infrastructure.persistence.entity.CopyEntity;
import bg.tuvarna.library.infrastructure.persistence.entity.LoanEntity;
import bg.tuvarna.library.infrastructure.persistence.entity.NotificationEntity;
import bg.tuvarna.library.infrastructure.persistence.entity.RegistrationEntity;

/**
 * Мапване между domain обектите и JPA entity класовете.
 * <ul>
 *     <li>{@code toDomain} – при четене от базата;</li>
 *     <li>{@code copyInto} – при запис: копира състоянието на domain обекта в entity-то
 *         (ново или вече заредено от Hibernate).</li>
 * </ul>
 */
public final class EntityMapper {

    private EntityMapper() {
    }

    // ---------- Account ----------
    public static Account toDomain(AccountEntity e) {
        return Account.restore(e.getId(), e.getEmail(), e.getPasswordHash(), e.getFullName(), e.getRole(),
            e.isActive(), e.getApprovedAt());
    }

    public static AccountEntity copyInto(Account d, AccountEntity e) {
        e.setEmail(d.getEmail());
        e.setPasswordHash(d.getPasswordHash());
        e.setFullName(d.getFullName());
        e.setRole(d.getRole());
        e.setActive(d.isActive());
        e.setApprovedAt(d.getApprovedAt());
        return e;
    }

    // ---------- Book ----------
    public static Book toDomain(BookEntity e) {
        return Book.restore(e.getId(), e.getTitle(), e.getAuthor(), e.getGenre(), e.getPublicationYear(),
            e.getDescription());
    }

    public static BookEntity copyInto(Book d, BookEntity e) {
        e.setTitle(d.getTitle());
        e.setAuthor(d.getAuthor());
        e.setGenre(d.getGenre());
        e.setPublicationYear(d.getPublicationYear());
        e.setDescription(d.getDescription());
        return e;
    }

    // ---------- Copy ----------
    public static Copy toDomain(CopyEntity e) {
        return Copy.restore(e.getId(), e.getBookId(), e.getInventoryNumber(), e.getState(), e.getCondition());
    }

    public static CopyEntity copyInto(Copy d, CopyEntity e) {
        e.setBookId(d.getBookId());
        e.setInventoryNumber(d.getInventoryNumber());
        e.setState(d.getState());
        e.setCondition(d.getCondition());
        return e;
    }

    // ---------- Loan ----------
    public static Loan toDomain(LoanEntity e) {
        return Loan.restore(e.getId(), e.getCopyId(), e.getReaderId(), e.getOperatorId(), e.getMode(),
            e.getBorrowedAt(), e.getDueDate(), e.getReturnedAt(), e.getReturnCondition());
    }

    public static LoanEntity copyInto(Loan d, LoanEntity e) {
        e.setCopyId(d.getCopyId());
        e.setReaderId(d.getReaderId());
        e.setOperatorId(d.getOperatorId());
        e.setMode(d.getMode());
        e.setBorrowedAt(d.getBorrowedAt());
        e.setDueDate(d.getDueDate());
        e.setReturnedAt(d.getReturnedAt());
        e.setReturnCondition(d.getReturnCondition());
        return e;
    }

    // ---------- Registration ----------
    public static Registration toDomain(RegistrationEntity e) {
        return Registration.restore(e.getId(), e.getFullName(), e.getEmail(), e.getPhone(), e.getMessage(),
            e.getStatus(), e.getSubmittedAt(), e.getReviewedAt(), e.getReviewerId(), e.getReaderId(),
            e.getRejectionReason());
    }

    public static RegistrationEntity copyInto(Registration d, RegistrationEntity e) {
        e.setFullName(d.getFullName());
        e.setEmail(d.getEmail());
        e.setPhone(d.getPhone());
        e.setMessage(d.getMessage());
        e.setStatus(d.getStatus());
        e.setSubmittedAt(d.getSubmittedAt());
        e.setReviewedAt(d.getReviewedAt());
        e.setReviewerId(d.getReviewerId());
        e.setReaderId(d.getReaderId());
        e.setRejectionReason(d.getRejectionReason());
        return e;
    }

    // ---------- Notification ----------
    public static Notification toDomain(NotificationEntity e) {
        return Notification.restore(e.getId(), e.getRecipientId(), e.getType(), e.getEventKey(), e.getMessage(),
            e.getCreatedAt(), e.isSeen());
    }

    public static NotificationEntity copyInto(Notification d, NotificationEntity e) {
        e.setRecipientId(d.getRecipientId());
        e.setType(d.getType());
        e.setEventKey(d.getEventKey());
        e.setMessage(d.getMessage());
        e.setCreatedAt(d.getCreatedAt());
        e.setSeen(d.isSeen());
        return e;
    }
}
