package bg.tuvarna.library.application.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.ForbiddenException;
import bg.tuvarna.library.application.dto.account.CreateAccountRequest;
import bg.tuvarna.library.application.dto.lending.BorrowRequest;
import bg.tuvarna.library.application.dto.notification.NotificationDto;
import bg.tuvarna.library.application.dto.notification.ScanResultDto;
import bg.tuvarna.library.application.dto.registration.ApplyRequest;
import bg.tuvarna.library.application.dto.registration.ApplyResponse;
import bg.tuvarna.library.application.dto.registration.ApproveRequest;
import bg.tuvarna.library.application.dto.registration.RegistrationDto;
import bg.tuvarna.library.application.dto.registration.RejectRequest;
import bg.tuvarna.library.application.support.TestLibrary;
import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.domain.lending.LoanMode;
import bg.tuvarna.library.domain.notification.NotificationType;
import bg.tuvarna.library.domain.registration.RegistrationStatus;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Функционални тестове: формуляр за профил, роли и известия. */
class RegistrationAndNotificationTest {

    private TestLibrary lib;

    @BeforeEach
    void setUp() {
        lib = new TestLibrary();
    }

    @Test
    void applicationNotifiesStaffAndApprovalCreatesReader() {
        ApplyResponse response = lib.registrationService.apply(
            new ApplyRequest("Елена Стоянова", "elena@mail.bg", "0888123456", "Студентка съм."));

        assertThat(response.status()).isEqualTo(RegistrationStatus.PENDING);
        assertThat(lib.notificationService.mine(lib.operator))
            .extracting(NotificationDto::type).containsExactly(NotificationType.NEW_REGISTRATION);
        assertThat(lib.notificationService.mine(lib.admin)).hasSize(1);

        RegistrationDto approved = lib.registrationService.approve(lib.operator, response.id(),
            new ApproveRequest("Start12345!"));

        assertThat(approved.status()).isEqualTo(RegistrationStatus.APPROVED);
        assertThat(approved.reviewerName()).isEqualTo("Оператор");
        assertThat(lib.accounts.findByEmail("elena@mail.bg")).get()
            .satisfies(a -> assertThat(a.getRole()).isEqualTo(Role.READER));
        assertThatThrownBy(() -> lib.registrationService.approve(lib.operator, response.id(),
            new ApproveRequest("Start12345!"))).hasMessageContaining("вече е обработено");
    }

    @Test
    void duplicateApplicationIsRejected() {
        lib.registrationService.apply(new ApplyRequest("Елена", "elena@mail.bg", null, null));

        assertThatThrownBy(() -> lib.registrationService.apply(new ApplyRequest("Елена", "ELENA@mail.bg", null, null)))
            .hasMessageContaining("чакащо заявление");
    }

    @Test
    void rejectionIsListedWithReason() {
        ApplyResponse response = lib.registrationService.apply(new ApplyRequest("Иван", "ivan@mail.bg", null, null));
        lib.registrationService.reject(lib.operator, response.id(), new RejectRequest("Непълни данни"));

        assertThat(lib.registrationService.search(lib.operator, RegistrationStatus.REJECTED))
            .singleElement()
            .satisfies(r -> assertThat(r.rejectionReason()).isEqualTo("Непълни данни"));
    }

    @Test
    void onlyAdminCreatesOperators() {
        CreateAccountRequest request = new CreateAccountRequest("Нов", "new@lib.bg", "Operator123!");

        assertThatThrownBy(() -> lib.accountService.createOperator(lib.operator, request))
            .isInstanceOf(ForbiddenException.class);
        assertThat(lib.accountService.createOperator(lib.admin, request).role()).isEqualTo(Role.OPERATOR);
    }

    @Test
    void overdueScanNotifiesReaderAndStaffOnlyOnce() {
        Actor reader = lib.newReader("Мария", "maria@lib.bg");
        lib.newBook("INV-001", "Под игото", "Роман", 2000, null);
        lib.lendingService.borrow(lib.operator, new BorrowRequest("INV-001", reader.id(), LoanMode.HOME));
        lib.advanceDays(15);

        ScanResultDto first = lib.notificationService.scanForEvents(lib.operator);
        ScanResultDto second = lib.notificationService.scanForEvents(lib.operator);

        assertThat(first.overdueNotifications()).isEqualTo(3); // читател + оператор + админ
        assertThat(second.overdueNotifications()).isZero();
        assertThat(lib.notificationService.mine(reader))
            .singleElement()
            .satisfies(n -> assertThat(n.message()).contains("Под игото"));
    }

    @Test
    void oldEditionsTriggerArchiveNotification() {
        lib.newBook("INV-OLD", "Стара книга", "Роман", 1950, null);
        lib.newBook("INV-NEW", "Нова книга", "Роман", 2024, null);

        ScanResultDto result = lib.notificationService.scanForEvents();

        assertThat(result.archiveNotifications()).isEqualTo(2); // по едно за оператора и админа
        assertThat(lib.notificationService.mine(lib.operator))
            .singleElement()
            .satisfies(n -> assertThat(n.message()).contains("INV-OLD"));
    }

    @Test
    void userCannotMarkSomeoneElsesNotification() {
        lib.registrationService.apply(new ApplyRequest("Иван", "ivan@mail.bg", null, null));
        Long operatorsNotification = lib.notificationService.mine(lib.operator).getFirst().id();
        Actor reader = lib.newReader("Мария", "maria@lib.bg");

        assertThatThrownBy(() -> lib.notificationService.markSeen(reader, operatorsNotification))
            .isInstanceOf(ForbiddenException.class);
        assertThat(lib.notificationService.markSeen(lib.operator, operatorsNotification).seen()).isTrue();
    }
}
