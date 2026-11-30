package bg.tuvarna.library.domain.catalog;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bg.tuvarna.library.domain.common.DomainException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class CopyTest {

    @Test
    void newCopyIsAvailableAndInventoryNumberIsNormalized() {
        Copy copy = Copy.create(1L, " inv-2026-001 ");

        assertThat(copy.getInventoryNumber()).isEqualTo("INV-2026-001");
        assertThat(copy.getState()).isEqualTo(CopyState.AVAILABLE);
        assertThat(copy.getCondition()).isEqualTo(CopyCondition.GOOD);
        assertThat(copy.isLendable()).isTrue();
    }

    @Test
    void invalidInventoryNumberIsRejected() {
        assertThatThrownBy(() -> Copy.create(1L, "№ 12")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> Copy.create(1L, "")).isInstanceOf(DomainException.class);
    }

    @Test
    void onlyDamagedCopiesCanBeDiscarded() {
        Copy good = Copy.restore(1L, 1L, "INV-1", CopyState.AVAILABLE, CopyCondition.GOOD);
        assertThatThrownBy(() -> good.discard(false)).hasMessageContaining("повредени");

        Copy damaged = Copy.restore(2L, 1L, "INV-2", CopyState.AVAILABLE, CopyCondition.DAMAGED);
        damaged.discard(false);
        assertThat(damaged.getState()).isEqualTo(CopyState.DISCARDED);
        assertThat(damaged.isLendable()).isFalse();
        assertThatThrownBy(() -> damaged.discard(false)).hasMessageContaining("вече е бракуван");
    }

    @Test
    void copyOnLoanCannotBeArchivedOrDiscarded() {
        Copy copy = Copy.restore(1L, 1L, "INV-1", CopyState.AVAILABLE, CopyCondition.DAMAGED);

        assertThatThrownBy(() -> copy.archive(true)).hasMessageContaining("зает");
        assertThatThrownBy(() -> copy.discard(true)).hasMessageContaining("зает");
    }

    @Test
    void archiveOnlyFromMainCollection() {
        Copy copy = Copy.restore(1L, 1L, "INV-1", CopyState.AVAILABLE, CopyCondition.WORN);
        copy.archive(false);

        assertThat(copy.getState()).isEqualTo(CopyState.ARCHIVED);
        assertThat(copy.isLendable()).isTrue();
        assertThatThrownBy(() -> copy.archive(false)).isInstanceOf(DomainException.class);
    }

    @Test
    void oldEditionsAreArchiveCandidates() {
        LocalDate today = LocalDate.of(2026, 11, 30);
        Book old = Book.create("Тютюн", "Димитър Димов", "Роман", 1951, null, today);
        Book fresh = Book.create("Нова", "Автор", "Роман", 2020, null, today);

        assertThat(old.isOldEdition(today, 20)).isTrue();
        assertThat(fresh.isOldEdition(today, 20)).isFalse();
    }

    @Test
    void bookYearCannotBeInTheFuture() {
        LocalDate today = LocalDate.of(2026, 11, 30);

        assertThatThrownBy(() -> Book.create("X", "Y", "Z", 2027, null, today))
            .hasMessageContaining("Годината");
    }
}
