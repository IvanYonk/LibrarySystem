package bg.tuvarna.library.application.dto.report;

import java.time.LocalDateTime;

public record AuditEntryDto(Long id, String actor, String action, String target, LocalDateTime createdAt) {
}
