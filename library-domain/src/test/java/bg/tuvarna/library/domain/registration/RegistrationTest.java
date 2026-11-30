package bg.tuvarna.library.domain.registration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;

class RegistrationTest {

    private static final LocalDateTime NOW = LocalDateTime.of(2026, 11, 30, 10, 0);

    @Test
    void newRegistrationIsPending() {
        Registration r = Registration.submit("Мария Петрова", "Maria@Mail.bg", null, "  ", NOW);

        assertThat(r.getStatus()).isEqualTo(RegistrationStatus.PENDING);
        assertThat(r.getEmail()).isEqualTo("maria@mail.bg");
        assertThat(r.getMessage()).isNull();
        assertThat(r.getSubmittedAt()).isEqualTo(NOW);
    }

    @Test
    void approvalLinksTheCreatedReaderAndCannotBeRepeated() {
        Registration r = Registration.submit("Мария", "m@mail.bg", null, null, NOW);

        r.approve(1L, 42L, NOW.plusHours(1));

        assertThat(r.getStatus()).isEqualTo(RegistrationStatus.APPROVED);
        assertThat(r.getReaderId()).isEqualTo(42L);
        assertThat(r.getReviewerId()).isEqualTo(1L);
        assertThatThrownBy(() -> r.reject(1L, "късно", NOW)).hasMessageContaining("вече е обработено");
    }

    @Test
    void rejectionRequiresReason() {
        Registration r = Registration.submit("Мария", "m@mail.bg", null, null, NOW);

        assertThatThrownBy(() -> r.reject(1L, " ", NOW)).hasMessageContaining("Причина");
        assertThat(r.getStatus()).isEqualTo(RegistrationStatus.PENDING);

        r.reject(1L, "Непълни данни", NOW);
        assertThat(r.getStatus()).isEqualTo(RegistrationStatus.REJECTED);
        assertThat(r.getRejectionReason()).isEqualTo("Непълни данни");
    }
}
