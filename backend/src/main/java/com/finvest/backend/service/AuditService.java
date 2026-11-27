package com.finvest.backend.service;

import com.finvest.backend.domain.AuditLog;
import com.finvest.backend.domain.User;
import com.finvest.backend.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

/** Writes the audit trail. Runs inside the caller's transaction, so the audit row commits or rolls back with the action. */
@Service
public class AuditService {
    private final AuditLogRepository repo;

    public AuditService(AuditLogRepository repo) {
        this.repo = repo;
    }

    public void log(User actor, String action, String entityType, Object entityId, String details) {
        AuditLog a = new AuditLog();
        a.setActorId(actor == null ? null : actor.getId());
        a.setAction(action);
        a.setEntityType(entityType);
        a.setEntityId(entityId == null ? null : String.valueOf(entityId));
        a.setDetails(details == null ? null : details.length() > 4000 ? details.substring(0, 4000) : details);
        repo.save(a);
    }
}
