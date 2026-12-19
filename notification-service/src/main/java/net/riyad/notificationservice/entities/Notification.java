package net.riyad.notificationservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "notifications", indexes = {
        @Index(name = "idx_notification_event", columnList = "eventId", unique = true),
        @Index(name = "idx_notification_customer", columnList = "customerId")
})
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** Identifiant unique de l'evenement Kafka : garantit l'idempotence. */
    @Column(nullable = false, unique = true, length = 64)
    private String eventId;

    @Column(nullable = false, length = 40)
    private String reference;

    @Column(nullable = false)
    private Long customerId;

    private String username;

    private String channel;

    @Column(nullable = false, length = 20)
    private String status;

    @Column(length = 500)
    private String reason;

    private String decidedAt;

    @Column(nullable = false)
    private Instant receivedAt;

    @Column(length = 1000)
    private String message;
}
