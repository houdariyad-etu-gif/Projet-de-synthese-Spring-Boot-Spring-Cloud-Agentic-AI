package net.riyad.auditservice.controllers;

import net.riyad.auditservice.dto.AuditEntryResponse;
import net.riyad.auditservice.repository.AuditEntryRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/audit")
public class AuditRestController {

    private final AuditEntryRepository repository;

    public AuditRestController(AuditEntryRepository repository) {
        this.repository = repository;
    }

    /** Historique complet des depots et decisions (conseiller). */
    @GetMapping
    public List<AuditEntryResponse> all() {
        return repository.findAllByOrderByRecordedAtDesc().stream()
                .map(AuditEntryResponse::from).toList();
    }

    /** Historique des depots et decisions pour une reference (conseiller). */
    @GetMapping("/{reference}")
    public List<AuditEntryResponse> byReference(@PathVariable String reference) {
        return repository.findByReferenceOrderByRecordedAtAsc(reference).stream()
                .map(AuditEntryResponse::from).toList();
    }
}
