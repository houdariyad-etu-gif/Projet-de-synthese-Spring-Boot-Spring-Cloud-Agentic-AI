package net.riyad.creditservice.service;

import net.riyad.creditservice.entities.Channel;
import net.riyad.creditservice.entities.CreditRequest;
import net.riyad.creditservice.entities.TelegramAccountLink;
import net.riyad.creditservice.entities.TelegramLinkCode;
import net.riyad.creditservice.repository.TelegramAccountLinkRepository;
import net.riyad.creditservice.repository.TelegramLinkCodeRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Service
public class TelegramService {

    private final TelegramLinkCodeRepository linkCodeRepository;
    private final TelegramAccountLinkRepository accountLinkRepository;
    private final CreditService creditService;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final long codeTtlMinutes;
    private final SecureRandom random = new SecureRandom();

    public TelegramService(TelegramLinkCodeRepository linkCodeRepository,
                           TelegramAccountLinkRepository accountLinkRepository,
                           CreditService creditService,
                           @Value("${credit.telegram.link-code-ttl-minutes:10}") long codeTtlMinutes) {
        this.linkCodeRepository = linkCodeRepository;
        this.accountLinkRepository = accountLinkRepository;
        this.creditService = creditService;
        this.codeTtlMinutes = codeTtlMinutes;
    }

    /** Genere un code de liaison pour un client authentifie (session Angular). */
    @Transactional
    public TelegramLinkCode generateLinkCode(Long customerId, String username) {
        String code;
        do {
            code = randomCode();
        } while (linkCodeRepository.findByCodeIgnoreCase(code).isPresent());
        TelegramLinkCode entity = TelegramLinkCode.builder()
                .code(code)
                .customerId(customerId)
                .username(username)
                .expiresAt(Instant.now().plus(codeTtlMinutes, ChronoUnit.MINUTES))
                .used(false)
                .build();
        return linkCodeRepository.save(entity);
    }

    /** Outil MCP: associe un chat Telegram a l'identite EBank via un code de liaison. */
    @Transactional
    public String linkTelegramAccount(String chatId, String code) {
        try {
            if (chatId == null || chatId.isBlank() || code == null || code.isBlank()) {
                return json(false, "Code de liaison ou chat Telegram manquant");
            }
            Optional<TelegramLinkCode> opt = linkCodeRepository.findByCodeIgnoreCase(code.trim());
            if (opt.isEmpty()) {
                return json(false, "Code de liaison invalide");
            }
            TelegramLinkCode linkCode = opt.get();
            if (linkCode.isUsed()) {
                return json(false, "Ce code a deja ete utilise. Generez un nouveau code dans Angular.");
            }
            if (linkCode.getExpiresAt().isBefore(Instant.now())) {
                return json(false, "Ce code a expire. Generez un nouveau code dans Angular.");
            }
            TelegramAccountLink link = accountLinkRepository.findByChatId(chatId.trim())
                    .orElseGet(() -> TelegramAccountLink.builder().chatId(chatId.trim()).build());
            link.setCustomerId(linkCode.getCustomerId());
            link.setUsername(linkCode.getUsername());
            link.setLinkedAt(Instant.now());
            accountLinkRepository.save(link);
            linkCode.setUsed(true);
            linkCodeRepository.save(linkCode);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", true);
            body.put("username", linkCode.getUsername());
            body.put("customerId", linkCode.getCustomerId());
            body.put("message", "Compte Telegram lie a l'identite EBank " + linkCode.getUsername());
            return objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            return json(false, "Erreur lors de la liaison: " + e.getMessage());
        }
    }

    /** Outil MCP: transmet une demande de credit confirmee par le client Telegram. */
    public String submitCreditRequest(String chatId, double amount, int durationMonths) {
        try {
            if (chatId == null || chatId.isBlank()) {
                return json(false, "Chat Telegram manquant");
            }
            Optional<TelegramAccountLink> opt = accountLinkRepository.findByChatId(chatId.trim());
            if (opt.isEmpty()) {
                return json(false, "Compte Telegram non lie. Utilisez /link CODE avec un code genere dans Angular.");
            }
            TelegramAccountLink link = opt.get();
            CreditRequest request = creditService.create(link.getCustomerId(), link.getUsername(),
                    BigDecimal.valueOf(amount), durationMonths, Channel.TELEGRAM);

            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", true);
            body.put("reference", request.getReference());
            body.put("status", request.getStatus().name());
            body.put("channel", request.getChannel().name());
            body.put("amount", request.getAmount());
            body.put("durationMonths", request.getDurationMonths());
            body.put("username", request.getUsername());
            body.put("message", "Votre demande de credit " + request.getReference() + " est enregistree et en attente de decision.");
            return objectMapper.writeValueAsString(body);
        } catch (IllegalArgumentException e) {
            return json(false, e.getMessage());
        } catch (Exception e) {
            return json(false, "Erreur lors de l'enregistrement de la demande: " + e.getMessage());
        }
    }

    private String randomCode() {
        String alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append(alphabet.charAt(random.nextInt(alphabet.length())));
        }
        return sb.toString();
    }

    private String json(boolean ok, String message) {
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("ok", ok);
            if (ok) {
                body.put("message", message);
            } else {
                body.put("error", message);
            }
            return objectMapper.writeValueAsString(body);
        } catch (Exception e) {
            return "{\"ok\":false,\"error\":\"Internal error\"}";
        }
    }
}
