package com.ticketing.service;

import com.ticketing.exception.UnauthorizedActionException;
import com.ticketing.model.Admin;
import com.ticketing.model.AuditEntry;
import com.ticketing.model.User;
import com.ticketing.repository.AuditEntryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class AuditService {

    private final AuditEntryRepository auditEntryRepository;

    public AuditService(AuditEntryRepository auditEntryRepository) {
        this.auditEntryRepository = auditEntryRepository;
    }

    public void record(String actor, String action, String details) {
        auditEntryRepository.save(new AuditEntry(actor, action, details));
    }

    public List<AuditEntry> findAll(User user) {
        if (!(user instanceof Admin)) {
            throw new UnauthorizedActionException("Only the admin can read the audit log");
        }
        return auditEntryRepository.findAllByOrderByIdDesc();
    }
}
