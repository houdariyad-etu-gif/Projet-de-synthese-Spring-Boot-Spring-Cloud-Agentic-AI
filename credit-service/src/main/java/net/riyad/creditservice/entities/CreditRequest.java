package net.riyad.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "credit_requests", indexes = {
        @Index(name = "idx_credit_request_reference", columnList = "reference", unique = true),
        @Index(name = "idx_credit_request_customer", columnList = "customerId")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 40)
    private String reference;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private String username;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Channel channel;

    @Column(nullable = false, precision = 15, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false)
    private Integer durationMonths;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private CreditStatus status;

    @Column(length = 500)
    private String reason;

    @Column(nullable = false)
    private Instant createdAt;

    private Instant decidedAt;

    private String decidedBy;

    @Version
    private Long version;
}
