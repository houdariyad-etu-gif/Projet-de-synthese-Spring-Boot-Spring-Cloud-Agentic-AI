package net.riyad.creditservice.events;

import net.riyad.creditservice.entities.CreditRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Component
public class CreditEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CreditEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String topic;

    public CreditEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                @Value("${credit.kafka.topic:credit-request-events}") String topic) {
        this.kafkaTemplate = kafkaTemplate;
        this.topic = topic;
    }

    /**
     * Publie l'evenement APRES l'enregistrement en base.
     * La reference de la demande est utilisee comme cle Kafka.
     */
    public void publish(CreditRequest request, String eventType) {
        Instant now = Instant.now();
        CreditEvent event = new CreditEvent(
                UUID.randomUUID().toString(),
                eventType,
                request.getReference(),
                request.getCustomerId(),
                request.getUsername(),
                request.getChannel().name(),
                request.getAmount(),
                request.getDurationMonths(),
                request.getStatus().name(),
                request.getReason(),
                request.getCreatedAt() != null ? request.getCreatedAt().toString() : null,
                request.getDecidedAt() != null ? request.getDecidedAt().toString() : null,
                request.getDecidedBy(),
                now.toString()
        );
        try {
            String payload = objectMapper.writeValueAsString(event);
            kafkaTemplate.send(topic, request.getReference(), payload).get(5, TimeUnit.SECONDS);
            log.info("Evenement Kafka publie: type={}, key={}, eventId={}", eventType, request.getReference(), event.eventId());
        } catch (Exception e) {
            log.error("Echec de publication Kafka pour {} ({}): {}", request.getReference(), eventType, e.getMessage());
        }
    }
}
