package net.riyad.creditservice.repository;

import net.riyad.creditservice.entities.TelegramAccountLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramAccountLinkRepository extends JpaRepository<TelegramAccountLink, Long> {
    Optional<TelegramAccountLink> findByChatId(String chatId);
}
