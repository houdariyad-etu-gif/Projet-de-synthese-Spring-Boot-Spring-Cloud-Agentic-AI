package net.riyad.creditservice.repository;

import net.riyad.creditservice.entities.TelegramLinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TelegramLinkCodeRepository extends JpaRepository<TelegramLinkCode, Long> {
    Optional<TelegramLinkCode> findByCodeIgnoreCase(String code);
}
