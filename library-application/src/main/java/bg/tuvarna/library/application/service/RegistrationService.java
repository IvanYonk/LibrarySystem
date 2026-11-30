package bg.tuvarna.library.application.service;

import bg.tuvarna.library.application.common.Actor;
import bg.tuvarna.library.application.common.NotFoundException;
import bg.tuvarna.library.application.dto.registration.ApplyRequest;
import bg.tuvarna.library.application.dto.registration.ApplyResponse;
import bg.tuvarna.library.application.dto.registration.ApproveRequest;
import bg.tuvarna.library.application.dto.registration.RegistrationDto;
import bg.tuvarna.library.application.dto.registration.RejectRequest;
import bg.tuvarna.library.application.mapper.RegistrationMapper;
import bg.tuvarna.library.application.port.AccountRepository;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.application.port.RegistrationRepository;
import bg.tuvarna.library.domain.account.Account;
import bg.tuvarna.library.domain.account.Role;
import bg.tuvarna.library.domain.common.DomainException;
import bg.tuvarna.library.domain.common.Guard;
import bg.tuvarna.library.domain.notification.NotificationType;
import bg.tuvarna.library.domain.registration.Registration;
import bg.tuvarna.library.domain.registration.RegistrationStatus;
import jakarta.transaction.Transactional;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

/** Use cases за формуляра за читателски профил: подаване, одобрение, отказ, справка. */
@Transactional
public class RegistrationService {

    private final RegistrationRepository registrations;
    private final AccountRepository accounts;
    private final AccountService accountService;
    private final NotificationService notificationService;
    private final AuditLog audit;
    private final Clock clock;

    public RegistrationService(RegistrationRepository registrations, AccountRepository accounts,
                               AccountService accountService, NotificationService notificationService,
                               AuditLog audit, Clock clock) {
        this.registrations = registrations;
        this.accounts = accounts;
        this.accountService = accountService;
        this.notificationService = notificationService;
        this.audit = audit;
        this.clock = clock;
    }

    /** Публичен формуляр – подава се без вход в системата. Служителите получават известие. */
    public ApplyResponse apply(ApplyRequest request) {
        String email = Guard.requireEmail(request.email());
        if (accounts.existsByEmail(email) || registrations.existsPendingByEmail(email)) {
            throw new DomainException("Вече има профил или чакащо заявление с този имейл.");
        }
        Registration registration = registrations.save(Registration.submit(request.fullName(), email,
            request.phone(), request.message(), LocalDateTime.now(clock)));
        notificationService.notifyStaff(NotificationType.NEW_REGISTRATION, "REGISTRATION:" + registration.getId(),
            "Ново заявление за читателски профил: " + registration.getFullName() + " (" + email + ").");
        audit.record("public", "APPLY", email);
        return new ApplyResponse(registration.getId(), registration.getStatus());
    }

    /** Одобрение: създава се читателски профил с начална парола, която операторът предава лично. */
    public RegistrationDto approve(Actor actor, Long registrationId, ApproveRequest request) {
        actor.requireStaff();
        Registration registration = lock(registrationId);
        registration.requirePending();
        Account reader = accountService.register(registration.getFullName(), registration.getEmail(),
            request.initialPassword(), Role.READER, actor.email());
        registration.approve(actor.id(), reader.getId(), LocalDateTime.now(clock));
        registrations.save(registration);
        audit.record(actor.email(), "APPROVE_REGISTRATION", registration.getEmail());
        return RegistrationMapper.toDto(registration, reviewerName(actor.id()));
    }

    public RegistrationDto reject(Actor actor, Long registrationId, RejectRequest request) {
        actor.requireStaff();
        Registration registration = lock(registrationId);
        registration.reject(actor.id(), request.reason(), LocalDateTime.now(clock));
        registrations.save(registration);
        audit.record(actor.email(), "REJECT_REGISTRATION", registration.getEmail());
        return RegistrationMapper.toDto(registration, reviewerName(actor.id()));
    }

    /** Справка за подадени формуляри (дата, статус, съдържание). */
    public List<RegistrationDto> search(Actor actor, RegistrationStatus status) {
        actor.requireStaff();
        List<Registration> found = registrations.search(status);
        Map<Long, String> reviewers = accounts.findAllById(found.stream()
                .map(Registration::getReviewerId).filter(Objects::nonNull).collect(Collectors.toSet()))
            .stream().collect(Collectors.toMap(Account::getId, Account::getFullName));
        return found.stream()
            .map(r -> RegistrationMapper.toDto(r, r.getReviewerId() == null ? null : reviewers.get(r.getReviewerId())))
            .toList();
    }

    private Registration lock(Long id) {
        return registrations.findByIdForUpdate(id).orElseThrow(NotFoundException.of("Заявлението"));
    }

    private String reviewerName(Long id) {
        return accounts.findById(id).map(Account::getFullName).orElse(null);
    }
}
