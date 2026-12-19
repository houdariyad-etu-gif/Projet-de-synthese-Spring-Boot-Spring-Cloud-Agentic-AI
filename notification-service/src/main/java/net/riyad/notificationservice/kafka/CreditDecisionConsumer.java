package net.riyad.notificationservice.kafka;

import net.riyad.notificationservice.entities.Notification;
import net.riyad.notificationservice.repository.NotificationRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

@Component
public class CreditDecisionConsumer {

    private static final Logger log = LoggerFactory.getLogger(CreditDecisionConsumer.class);

    private final NotificationRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CreditDecisionConsumer(NotificationRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = "${credit.kafka.topic:credit-request-events}", groupId = "${spring.kafka.consumer.group-id:notification-service}")
    public void onMessage(ConsumerRecord<String, String> record) {
        try {
            CreditEvent event = objectMapper.readValue(record.value(), CreditEvent.class);
            if (!CreditEvent.DECIDED.equals(event.eventType())) {
                return;
            }
            if (event.eventId() == null || event.eventId().isBlank()) {
                log.warn("Evenement de decision sans eventId ignore (key={})", record.key());
                return;
            }
            // Idempotence : un meme evenement recu plusieurs fois ne cree qu'une notification
            if (repository.existsByEventId(event.eventId())) {
                log.info("Evenement deja traite, doublon ignore: eventId={}, reference={}", event.eventId(), event.reference());
                return;
            }
            String message = "Votre demande de credit " + event.reference() + " a ete "
                    + ("ACCEPTED".equals(event.status()) ? "acceptee" : "refusee")
                    + (event.reason() != null && !event.reason().isBlank() ? " (motif : " + event.reason() + ")" : "") + ".";
            Notification notification = Notification.builder()
                    .eventId(event.eventId())
                    .reference(event.reference())
                    .customerId(event.customerId())
                    .username(event.username())
                    .channel(event.channel())
                    .status(event.status())
                    .reason(event.reason())
                    .decidedAt(event.decidedAt())
                    .receivedAt(Instant.now())
                    .message(message)
                    .build();
            try {
                repository.save(notification);
                log.info("Notification creee: eventId={}, reference={}, customerId={}", event.eventId(), event.reference(), event.customerId());
            } catch (DataIntegrityViolationException dup) {
                log.info("Doublon detecte par la base, ignore: eventId={}", event.eventId());
            }
        } catch (Exception e) {
            log.error("Impossible de traiter le message Kafka (key={}): {}", record.key(), e.getMessage());
        }
    }
}
