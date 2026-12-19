package net.riyad.notificationservice.repository;

import net.riyad.notificationservice.entities.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    boolean existsByEventId(String eventId);
    List<Notification> findByCustomerIdOrderByReceivedAtDesc(Long customerId);
}
