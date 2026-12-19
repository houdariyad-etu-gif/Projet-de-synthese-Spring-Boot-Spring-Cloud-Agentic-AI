package net.riyad.auditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "audit_entries", indexes = {
        @Index(name = "idx_audit_event", columnList = "eventId", unique = true),
        @Index(name = "idx_audit_reference", columnList = "reference")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class AuditEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String eventId;

    @Column(nullable = false, length = 40)
    private String eventType;

    @Column(nullable = false, length = 40)
    private String reference;

    private Long customerId;
    private String username;
    private String channel;
    private BigDecimal amount;
    private Integer durationMonths;
    private String status;

    @Column(length = 500)
    private String reason;

    private String decidedBy;
    private String occurredAt;

    @Column(nullable = false)
    private Instant recordedAt;
}
