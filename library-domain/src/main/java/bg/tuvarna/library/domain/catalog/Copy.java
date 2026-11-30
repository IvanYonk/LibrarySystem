package bg.tuvarna.library.domain.catalog;

import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.common.Guard;
import java.util.Locale;
import java.util.regex.Pattern;

/** Физически екземпляр на книга с уникален инвентарен номер. */
public class Copy {

    private static final Pattern INVENTORY_NUMBER = Pattern.compile("^[A-Z0-9][A-Z0-9-]{2,29}$");

    private Long id;
    private final Long bookId;
    private final String inventoryNumber;
    private CopyState state;
    private CopyCondition condition;

    private Copy(Long id, Long bookId, String inventoryNumber, CopyState state, CopyCondition condition) {
        this.id = id;
        this.bookId = bookId;
        this.inventoryNumber = inventoryNumber;
        this.state = state;
        this.condition = condition;
    }

    public static Copy create(Long bookId, String inventoryNumber) {
        String number = Guard.requireText(inventoryNumber, "Инвентарен номер", 30).toUpperCase(Locale.ROOT);
        if (!INVENTORY_NUMBER.matcher(number).matches()) {
            throw new DomainException(
                "Инвентарният номер може да съдържа латински букви, цифри и тире (3–30 символа).");
        }
        return new Copy(null, Guard.requireNotNull(bookId, "Книга"), number, CopyState.AVAILABLE, CopyCondition.GOOD);
    }

    public static Copy restore(Long id, Long bookId, String inventoryNumber, CopyState state, CopyCondition condition) {
        return new Copy(id, bookId, inventoryNumber, state, condition);
    }

    /** Може ли изобщо да бъде даден (в читалня или за вкъщи). */
    public boolean isLendable() {
        return state != CopyState.DISCARDED && condition != CopyCondition.DAMAGED;
    }

    /** Архивиране на старо издание – след това се ползва само в читалня. */
    public void archive(boolean onLoan) {
        if (onLoan) {
            throw new DomainException("Екземплярът е зает и не може да бъде архивиран.");
        }
        if (state != CopyState.AVAILABLE) {
            throw new DomainException("Само екземпляр от основния фонд може да бъде архивиран.");
        }
        state = CopyState.ARCHIVED;
    }

    /** Бракуване – само на повредени екземпляри, окончателно. */
    public void discard(boolean onLoan) {
        if (onLoan) {
            throw new DomainException("Екземплярът е зает и не може да бъде бракуван.");
        }
        if (state == CopyState.DISCARDED) {
            throw new DomainException("Екземплярът вече е бракуван.");
        }
        if (condition != CopyCondition.DAMAGED) {
            throw new DomainException("Бракуват се само повредени екземпляри.");
        }
        state = CopyState.DISCARDED;
    }

    /** Отбелязва физическото състояние (при връщане или преглед). */
    public void updateCondition(CopyCondition newCondition) {
        if (state == CopyState.DISCARDED) {
            throw new DomainException("Екземплярът е бракуван.");
        }
        this.condition = Guard.requireNotNull(newCondition, "Състояние");
    }

    public void assignId(Long id) {
        this.id = id;
    }

    public Long getId() {
        return id;
    }

    public Long getBookId() {
        return bookId;
    }

    public String getInventoryNumber() {
        return inventoryNumber;
    }

    public CopyState getState() {
        return state;
    }

    public CopyCondition getCondition() {
        return condition;
    }
}
