package ba.riboshop.service;

import ba.riboshop.domain.AuditLog;
import ba.riboshop.domain.UserAccount;
import ba.riboshop.repo.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.Instant;

@Service
public class AuditService {
    private final AuditLogRepository audits;

    public AuditService(AuditLogRepository audits) {
        this.audits = audits;
    }

    public void log(UserAccount actor, String action, String entityType, Long entityId, String details) {
        AuditLog row = new AuditLog();
        row.setActor(actor);
        row.setAction(action);
        row.setEntityType(entityType);
        row.setEntityId(entityId);
        row.setDetails(details == null ? null : details.substring(0, Math.min(details.length(), 4000)));
        row.setCreatedAt(Instant.now());
        audits.save(row);
    }
}
