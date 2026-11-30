package bg.tuvarna.library.domain.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bg.tuvarna.library.domain.common.DomainException;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;

class AccountTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 30);

    @Test
    void emailIsNormalizedAndValidated() {
        Account account = Account.create(" Ivan@Library.BG ", "hash", "Иван", Role.READER, TODAY);

        assertThat(account.getEmail()).isEqualTo("ivan@library.bg");
        assertThat(account.isActive()).isTrue();
        assertThat(account.getApprovedAt()).isEqualTo(TODAY);
        assertThatThrownBy(() -> Account.create("not-an-email", "hash", "Иван", Role.READER, TODAY))
            .isInstanceOf(DomainException.class);
    }

    @Test
    void readerWithActiveLoansCannotBeDeactivated() {
        Account reader = Account.create("r@lib.bg", "hash", "Читател", Role.READER, TODAY);

        assertThatThrownBy(() -> reader.deactivate(true)).hasMessageContaining("невърнати");
        reader.deactivate(false);
        assertThat(reader.isActive()).isFalse();
        assertThatThrownBy(() -> reader.deactivate(false)).hasMessageContaining("вече е отписан");
    }

    @Test
    void onlyReadersCanBeDeactivated() {
        Account operator = Account.create("op@lib.bg", "hash", "Оператор", Role.OPERATOR, TODAY);

        assertThatThrownBy(() -> operator.deactivate(false)).hasMessageContaining("само читатели");
    }

    @Test
    void adminAndOperatorAreStaff() {
        assertThat(Role.ADMIN.isStaff()).isTrue();
        assertThat(Role.OPERATOR.isStaff()).isTrue();
        assertThat(Role.READER.isStaff()).isFalse();
    }

    @Test
    void passwordPolicy() {
        assertThatCode(() -> PasswordPolicy.validate("Library2026")).doesNotThrowAnyException();
        assertThatThrownBy(() -> PasswordPolicy.validate("short1")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("onlyletters")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("1234567890")).isInstanceOf(DomainException.class);
        assertThatThrownBy(() -> PasswordPolicy.validate("я1".repeat(40))).hasMessageContaining("дълга");
    }
}
