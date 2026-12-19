package net.riyad.notificationservice.controllers;

import net.riyad.notificationservice.dto.NotificationResponse;
import net.riyad.notificationservice.repository.NotificationRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/notifications")
public class NotificationRestController {

    private final NotificationRepository repository;

    public NotificationRestController(NotificationRepository repository) {
        this.repository = repository;
    }

    /** Notifications du client connecte uniquement. */
    @GetMapping("/my")
    public List<NotificationResponse> myNotifications(@AuthenticationPrincipal Jwt jwt) {
        Object claim = jwt.getClaim("customerId");
        if (claim == null) {
            throw new AccessDeniedException("Profil client non lie (claim customerId absent)");
        }
        Long customerId;
        try {
            customerId = Long.valueOf(String.valueOf(claim));
        } catch (NumberFormatException e) {
            throw new AccessDeniedException("Identifiant client invalide dans le jeton");
        }
        return repository.findByCustomerIdOrderByReceivedAtDesc(customerId).stream()
                .map(NotificationResponse::from).toList();
    }
}
