package bg.tuvarna.library.domain.registration;

import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.common.Guard;
import java.time.LocalDateTime;

/** Формуляр (заявление) за откриване на читателски профил. */
public class Registration {

    private Long id;
    private final String fullName;
    private final String email;
    private final String phone;
    private final String message;
    private RegistrationStatus status;
    private final LocalDateTime submittedAt;
    private LocalDateTime reviewedAt;
    private Long reviewerId;
    private Long readerId;
    private String rejectionReason;

    private Registration(Long id, String fullName, String email, String phone, String message,
                         RegistrationStatus status, LocalDateTime submittedAt, LocalDateTime reviewedAt,
                         Long reviewerId, Long readerId, String rejectionReason) {
        this.id = id;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.message = message;
        this.status = status;
        this.submittedAt = submittedAt;
        this.reviewedAt = reviewedAt;
        this.reviewerId = reviewerId;
        this.readerId = readerId;
        this.rejectionReason = rejectionReason;
    }

    public static Registration submit(String fullName, String email, String phone, String message,
                                      LocalDateTime now) {
        return new Registration(
            null,
            Guard.requireText(fullName, "Име", 150),
            Guard.requireEmail(email),
            Guard.optionalText(phone, "Телефон", 30),
            Guard.optionalText(message, "Съобщение", 1000),
            RegistrationStatus.PENDING,
            now,
            null,
            null,
            null,
            null
        );
    }

    public static Registration restore(Long id, String fullName, String email, String phone, String message,
                                       RegistrationStatus status, LocalDateTime submittedAt,
                                       LocalDateTime reviewedAt, Long reviewerId, Long readerId,
                                       String rejectionReason) {
        return new Registration(id, fullName, email, phone, message, status, submittedAt, reviewedAt,
            reviewerId, readerId, rejectionReason);
    }

    public void approve(Long reviewerId, Long createdReaderId, LocalDateTime now) {
        requirePending();
        this.status = RegistrationStatus.APPROVED;
        this.reviewerId = Guard.requireNotNull(reviewerId, "Оператор");
        this.readerId = Guard.requireNotNull(createdReaderId, "Читател");
        this.reviewedAt = now;
    }

    public void reject(Long reviewerId, String reason, LocalDateTime now) {
        requirePending();
        this.rejectionReason = Guard.requireText(reason, "Причина за отказ", 500);
        this.status = RegistrationStatus.REJECTED;
        this.reviewerId = Guard.requireNotNull(reviewerId, "Оператор");
        this.reviewedAt = now;
    }

    public void requirePending() {
        if (status != RegistrationStatus.PENDING) {
            throw new DomainException("Заявлението вече е обработено.");
        }
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public String getMessage() {
        return message;
    }

    public RegistrationStatus getStatus() {
        return status;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public LocalDateTime getReviewedAt() {
        return reviewedAt;
    }

    public Long getReviewerId() {
        return reviewerId;
    }

    public Long getReaderId() {
        return readerId;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }
}
