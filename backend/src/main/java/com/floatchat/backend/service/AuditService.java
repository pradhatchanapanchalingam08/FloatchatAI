package com.floatchat.backend.service;

import com.floatchat.backend.model.AuditLog;
import com.floatchat.backend.model.AuditLog;
import com.floatchat.backend.repository.AuditLogRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Writes the audit trail in its own transaction so a failed business operation still leaves a record. */
@Service
@RequiredArgsConstructor
public class AuditService {

    private final AuditLogRepository repository;

    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void record(String actorEmail, String action, String details) {
        repository.save(AuditLog.builder().actorEmail(actorEmail).action(action).details(details).build());
    }
}
