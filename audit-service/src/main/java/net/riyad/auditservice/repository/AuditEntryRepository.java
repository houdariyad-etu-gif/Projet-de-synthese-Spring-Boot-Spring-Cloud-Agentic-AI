package net.riyad.auditservice.repository;

import net.riyad.auditservice.entities.AuditEntry;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditEntryRepository extends JpaRepository<AuditEntry, Long> {
    boolean existsByEventId(String eventId);
    List<AuditEntry> findByReferenceOrderByRecordedAtAsc(String reference);
    List<AuditEntry> findAllByOrderByRecordedAtDesc();
}
