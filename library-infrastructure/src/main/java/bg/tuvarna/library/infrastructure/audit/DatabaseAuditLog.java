package bg.tuvarna.library.infrastructure.audit;

import bg.tuvarna.library.application.dto.report.AuditEntryDto;
import bg.tuvarna.library.application.port.AuditLog;
import bg.tuvarna.library.infrastructure.persistence.entity.AuditEventEntity;
import bg.tuvarna.library.infrastructure.persistence.jpa.AuditEventJpaRepository;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.List;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

/**
 * Модул за регистриране на събития:
 * <ul>
 *     <li>всяко действие се записва в таблица audit_events (вижда се в справката „Одит“);</li>
 *     <li>и се логва през Log4j2 с logger „AUDIT“, който пише в отделен файл logs/audit.log.</li>
 * </ul>
 */
@Component
public class DatabaseAuditLog implements AuditLog {

    /** Отделен Log4j2 logger – конфигуриран в log4j2-spring.xml. */
    private static final Logger AUDIT = LogManager.getLogger("AUDIT");

    private final AuditEventJpaRepository repository;
    private final Clock clock;

    public DatabaseAuditLog(AuditEventJpaRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public void record(String actor, String action, String target) {
        AuditEventEntity event = new AuditEventEntity();
        event.setActor(truncate(actor, 120));
        event.setAction(truncate(action, 60));
        event.setTarget(truncate(target, 300));
        event.setCreatedAt(LocalDateTime.now(clock));
        repository.save(event);
        AUDIT.info("actor={} action={} target={}", event.getActor(), event.getAction(), event.getTarget());
    }

    @Override
    public List<AuditEntryDto> latest(int limit) {
        return repository.findAllByOrderByIdDesc(PageRequest.of(0, limit)).stream()
            .map(e -> new AuditEntryDto(e.getId(), e.getActor(), e.getAction(), e.getTarget(), e.getCreatedAt()))
            .toList();
    }

    private static String truncate(String value, int max) {
        if (value == null) {
            return null;
        }
        return value.length() <= max ? value : value.substring(0, max);
    }
}
