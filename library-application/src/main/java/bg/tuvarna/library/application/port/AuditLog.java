package bg.tuvarna.library.application.port;

import bg.tuvarna.library.application.dto.report.AuditEntryDto;
import java.util.List;

/** Порт за регистриране на събития (одит): запис в базата + Log4j2. */
public interface AuditLog {

    void record(String actor, String action, String target);

    List<AuditEntryDto> latest(int limit);
}
