package net.riyad.auditservice.kafka;

import net.riyad.auditservice.entities.AuditEntry;
import net.riyad.auditservice.repository.AuditEntryRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

@Component
public class CreditAuditConsumer {

    private static final Logger log = LoggerFactory.getLogger(CreditAuditConsumer.class);

    private final AuditEntryRepository repository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public CreditAuditConsumer(AuditEntryRepository repository) {
        this.repository = repository;
    }

    @KafkaListener(topics = "${credit.kafka.topic:credit-request-events}", groupId = "${spring.kafka.consumer.group-id:audit-service}")
    public void onMessage(ConsumerRecord<String, String> record) {
        try {
            CreditEvent event = objectMapper.readValue(record.value(), CreditEvent.class);
            if (event.eventId() == null || event.eventId().isBlank()) {
                log.warn("Evenement d'audit sans eventId ignore (key={})", record.key());
                return;
            }
            if (repository.existsByEventId(event.eventId())) {
                log.info("Evenement d'audit deja enregistre, doublon ignore: eventId={}", event.eventId());
                return;
            }
            AuditEntry entry = AuditEntry.builder()
                    .eventId(event.eventId())
                    .eventType(event.eventType())
                    .reference(event.reference())
                    .customerId(event.customerId())
                    .username(event.username())
                    .channel(event.channel())
                    .amount(event.amount())
                    .durationMonths(event.durationMonths())
                    .status(event.status())
                    .reason(event.reason())
                    .decidedBy(event.decidedBy())
                    .occurredAt(event.occurredAt())
                    .recordedAt(Instant.now())
                    .build();
            try {
                repository.save(entry);
                log.info("Audit enregistre: type={}, reference={}, eventId={}", event.eventType(), event.reference(), event.eventId());
            } catch (DataIntegrityViolationException dup) {
                log.info("Doublon d'audit detecte par la base, ignore: eventId={}", event.eventId());
            }
        } catch (Exception e) {
            log.error("Impossible de traiter le message Kafka (key={}): {}", record.key(), e.getMessage());
        }
    }
}
