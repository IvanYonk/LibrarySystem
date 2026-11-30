package bg.tuvarna.library.domain.account;

import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.common.Guard;
import java.time.LocalDate;

/** Потребителски профил: администратор, оператор или читател. */
public class Account {

    private Long id;
    private final String email;
    private final String passwordHash;
    private final String fullName;
    private final Role role;
    private boolean active;
    private final LocalDate approvedAt;

    private Account(Long id, String email, String passwordHash, String fullName, Role role,
                    boolean active, LocalDate approvedAt) {
        this.id = id;
        this.email = email;
        this.passwordHash = passwordHash;
        this.fullName = fullName;
        this.role = role;
        this.active = active;
        this.approvedAt = approvedAt;
    }

    /** Нов профил. Паролата трябва вече да е хеширана. */
    public static Account create(String email, String passwordHash, String fullName, Role role, LocalDate today) {
        return new Account(
            null,
            Guard.requireEmail(email),
            Guard.requireText(passwordHash, "Парола", 100),
            Guard.requireText(fullName, "Име", 150),
            Guard.requireNotNull(role, "Роля"),
            true,
            today
        );
    }

    /** Възстановяване на съществуващ профил (от базата). */
    public static Account restore(Long id, String email, String passwordHash, String fullName, Role role,
                                  boolean active, LocalDate approvedAt) {
        return new Account(id, email, passwordHash, fullName, role, active, approvedAt);
    }

    /** Отписване на читател. Не е позволено, докато има невърнати книги. */
    public void deactivate(boolean hasActiveLoans) {
        if (role != Role.READER) {
            throw new DomainException("Могат да се отписват само читатели.");
        }
        if (!active) {
            throw new DomainException("Читателят вече е отписан.");
        }
        if (hasActiveLoans) {
            throw new DomainException("Читателят има невърнати книги. Първо те трябва да бъдат върнати.");
        }
        active = false;
    }

    public void requireActiveReader() {
        if (role != Role.READER || !active) {
            throw new DomainException("Изберете активен читател.");
        }
    }

    public boolean isStaff() {
        return role.isStaff();
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public boolean isActive() {
        return active;
    }

    public LocalDate getApprovedAt() {
        return approvedAt;
    }
}
