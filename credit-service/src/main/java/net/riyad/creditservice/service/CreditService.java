package net.riyad.creditservice.service;

import net.riyad.creditservice.dto.CreateCreditRequest;
import net.riyad.creditservice.dto.DashboardResponse;
import net.riyad.creditservice.dto.DecisionRequest;
import net.riyad.creditservice.entities.Channel;
import net.riyad.creditservice.entities.CreditRequest;
import net.riyad.creditservice.entities.CreditStatus;
import net.riyad.creditservice.events.CreditEvent;
import net.riyad.creditservice.events.CreditEventPublisher;
import net.riyad.creditservice.exceptions.ConflictException;
import net.riyad.creditservice.exceptions.NotFoundException;
import net.riyad.creditservice.repository.CreditRequestRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Locale;

@Service
public class CreditService {

    private static final int MIN_AMOUNT = 100;
    private static final int MIN_DURATION = 1;
    private static final int MAX_DURATION = 360;

    private final CreditRequestRepository repository;
    private final CreditEventPublisher publisher;
    private final SecureRandom random = new SecureRandom();

    public CreditService(CreditRequestRepository repository, CreditEventPublisher publisher) {
        this.repository = repository;
        this.publisher = publisher;
    }

    @Transactional
    public CreditRequest create(Long customerId, String username, BigDecimal amount,
                                Integer durationMonths, Channel channel) {
        validate(amount, durationMonths);
        CreditRequest request = CreditRequest.builder()
                .reference(generateReference())
                .customerId(customerId)
                .username(username)
                .channel(channel)
                .amount(amount.setScale(2, java.math.RoundingMode.HALF_UP))
                .durationMonths(durationMonths)
                .status(CreditStatus.PENDING)
                .createdAt(Instant.now())
                .build();
        CreditRequest saved = repository.save(request);
        // Evenement publie apres l'enregistrement en base, cle = reference
        publisher.publish(saved, CreditEvent.CREATED);
        return saved;
    }

    public List<CreditRequest> getMyRequests(Long customerId) {
        return repository.findByCustomerIdOrderByCreatedAtDesc(customerId);
    }

    public List<CreditRequest> getAllRequests() {
        return repository.findAllByOrderByCreatedAtDesc();
    }

    public CreditRequest getByReference(String reference, Long customerId, boolean advisor) {
        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new NotFoundException("Demande introuvable: " + reference));
        if (!advisor && !request.getCustomerId().equals(customerId)) {
            throw new AccessDeniedException("Vous ne pouvez pas consulter la demande d'un autre client");
        }
        return request;
    }

    @Transactional
    public CreditRequest decide(String reference, DecisionRequest decision, String advisorUsername) {
        CreditRequest request = repository.findByReference(reference)
                .orElseThrow(() -> new NotFoundException("Demande introuvable: " + reference));
        if (request.getStatus() != CreditStatus.PENDING) {
            throw new ConflictException("Cette demande a deja ete traitee (" + request.getStatus() + ")");
        }
        CreditStatus newStatus;
        try {
            newStatus = CreditStatus.valueOf(decision.decision().trim().toUpperCase(Locale.ROOT));
        } catch (Exception e) {
            throw new IllegalArgumentException("Decision invalide: utilisez ACCEPTED ou REFUSED");
        }
        if (newStatus == CreditStatus.PENDING) {
            throw new IllegalArgumentException("Decision invalide: utilisez ACCEPTED ou REFUSED");
        }
        request.setStatus(newStatus);
        request.setReason(decision.reason().trim());
        request.setDecidedAt(Instant.now());
        request.setDecidedBy(advisorUsername);
        CreditRequest saved = repository.save(request);
        publisher.publish(saved, CreditEvent.DECIDED);
        return saved;
    }

    public DashboardResponse dashboard(LocalDate from, LocalDate to) {
        Instant fromInstant = from != null ? from.atStartOfDay(ZoneOffset.UTC).toInstant() : null;
        Instant toExclusive = to != null ? to.plusDays(1).atStartOfDay(ZoneOffset.UTC).toInstant() : null;

        List<CreditRequest> requests = repository.findAll().stream()
                .filter(r -> fromInstant == null || !r.getCreatedAt().isBefore(fromInstant))
                .filter(r -> toExclusive == null || r.getCreatedAt().isBefore(toExclusive))
                .toList();

        long pending = requests.stream().filter(r -> r.getStatus() == CreditStatus.PENDING).count();
        long accepted = requests.stream().filter(r -> r.getStatus() == CreditStatus.ACCEPTED).count();
        long refused = requests.stream().filter(r -> r.getStatus() == CreditStatus.REFUSED).count();
        List<CreditRequest> treated = requests.stream()
                .filter(r -> r.getStatus() != CreditStatus.PENDING && r.getDecidedAt() != null)
                .toList();
        double avgSeconds = treated.isEmpty() ? 0.0 : treated.stream()
                .mapToLong(r -> Math.max(0L, Duration.between(r.getCreatedAt(), r.getDecidedAt()).getSeconds()))
                .average().orElse(0.0);
        double avgHours = Math.round((avgSeconds / 3600.0) * 100.0) / 100.0;
        avgSeconds = Math.round(avgSeconds * 100.0) / 100.0;

        return new DashboardResponse(pending, accepted, refused, requests.size(), treated.size(),
                avgHours, avgSeconds, from, to);
    }

    private void validate(BigDecimal amount, Integer durationMonths) {
        if (amount == null || amount.compareTo(BigDecimal.valueOf(MIN_AMOUNT)) < 0) {
            throw new IllegalArgumentException("Le montant doit etre au moins " + MIN_AMOUNT + " MAD");
        }
        if (amount.compareTo(BigDecimal.valueOf(10_000_000)) > 0) {
            throw new IllegalArgumentException("Le montant ne peut pas depasser 10 000 000 MAD");
        }
        if (durationMonths == null || durationMonths < MIN_DURATION || durationMonths > MAX_DURATION) {
            throw new IllegalArgumentException("La duree doit etre entre 1 et 360 mois");
        }
    }

    private String generateReference() {
        String reference;
        do {
            StringBuilder sb = new StringBuilder("CR-");
            String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
            for (int i = 0; i < 8; i++) {
                sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
            }
            reference = sb.toString();
        } while (repository.existsByReference(reference));
        return reference;
    }
}
