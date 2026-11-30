package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.ForbiddenException;
import bg.tuvarna.library.application.common.NotFoundException;
import bg.tuvarna.library.application.dto.notification.NotificationDto;
import bg.tuvarna.library.application.dto.notification.ScanResultDto;
import bg.tuvarna.library.application.dto.report.ArchiveCandidateDto;
import bg.tuvarna.library.application.dto.report.OverdueLoanDto;
import bg.tuvarna.library.application.mapper.NotificationMapper;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.application.port.NotificationRepository;
import bg.tuvarna.library.application.port.ReportQueries;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.lending.LendingPolicy;
import bg.tuvarna.library.domain.notification.Notification;
import bg.tuvarna.library.domain.notification.NotificationType;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Известия за събития: нови заявления, просрочени книги, книги за архивиране.
 * Всяко събитие има ключ ({@code eventKey}) и не се изпраща повторно на същия потребител.
 */
@Transactional
public class NotificationService {

    private static final Logger LOG = LogManager.getLogger(NotificationService.class);

    private final NotificationRepository notifications;
    private final AccountRepository accounts;
    private final ReportQueries reports;
    private final LendingPolicy policy;
    private final Clock clock;

    public NotificationService(NotificationRepository notifications, AccountRepository accounts,
                               ReportQueries reports, LendingPolicy policy, Clock clock) {
        this.notifications = notifications;
        this.accounts = accounts;
        this.reports = reports;
        this.policy = policy;
        this.clock = clock;
    }

    /** Известие до всички активни служители. */
    public int notifyStaff(NotificationType type, String eventKey, String message) {
        int created = 0;
        for (Account staff : accounts.findActiveStaff()) {
            if (notify(staff.getId(), type, eventKey, message)) {
                created++;
            }
        }
        return created;
    }

    /** Създава известието, ако този потребител още не го е получил. */
    public boolean notify(Long recipientId, NotificationType type, String eventKey, String message) {
        if (notifications.exists(recipientId, eventKey)) {
            return false;
        }
        notifications.save(Notification.create(recipientId, type, eventKey, message, LocalDateTime.now(clock)));
        return true;
    }

    /** Ръчна проверка от служител (бутон в интерфейса). */
    public ScanResultDto scanForEvents(Actor actor) {
        actor.requireStaff();
        return scanForEvents();
    }

    /** Проверка за просрочени книги и стари издания. Вика се и автоматично по график. */
    public ScanResultDto scanForEvents() {
        LocalDate today = LocalDate.now(clock);
        int overdueCount = 0;
        for (OverdueLoanDto overdue : reports.overdueLoans(today)) {
            String key = "OVERDUE:" + overdue.loanId();
            String text = "Просрочена книга „" + overdue.bookTitle() + "“ (" + overdue.inventoryNumber()
                + "), срок " + overdue.dueDate() + ".";
            if (notify(overdue.readerId(), NotificationType.OVERDUE_LOAN, key, text + " Моля, върнете я.")) {
                overdueCount++;
            }
            overdueCount += notifyStaff(NotificationType.OVERDUE_LOAN, key, text + " Читател: " + overdue.readerName());
        }
        int archiveCount = 0;
        for (ArchiveCandidateDto candidate : reports.archiveCandidates(today, policy.archiveAfterYears())) {
            archiveCount += notifyStaff(
                NotificationType.ARCHIVE_RECOMMENDED,
                "ARCHIVE:" + candidate.copyId(),
                "За архивиране: „" + candidate.bookTitle() + "“ (" + candidate.inventoryNumber() + "), издание "
                    + candidate.publicationYear() + " г."
            );
        }
        if (overdueCount + archiveCount > 0) {
            LOG.info("Event scan created {} overdue and {} archive notifications", overdueCount, archiveCount);
        }
        return new ScanResultDto(overdueCount, archiveCount);
    }

    public List<NotificationDto> mine(Actor actor) {
        return notifications.findByRecipient(actor.id()).stream().map(NotificationMapper::toDto).toList();
    }

    public NotificationDto markSeen(Actor actor, Long notificationId) {
        Notification notification = notifications.findById(notificationId)
            .orElseThrow(NotFoundException.of("Известието"));
        if (!notification.belongsTo(actor.id())) {
            throw new ForbiddenException("Известието не е ваше.");
        }
        notification.markSeen();
        return NotificationMapper.toDto(notifications.save(notification));
    }
}
