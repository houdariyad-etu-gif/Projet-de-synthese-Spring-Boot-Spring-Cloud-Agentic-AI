package net.riyad.creditservice.entities;

import jakarta.persistence.*;
import lombok.*;

import java.time.Instant;

@Entity
@Table(name = "telegram_account_links")
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class TelegramAccountLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 64)
    private String chatId;

    @Column(nullable = false)
    private Long customerId;

    @Column(nullable = false)
    private String username;

    @Column(nullable = false)
    private Instant linkedAt;
}
