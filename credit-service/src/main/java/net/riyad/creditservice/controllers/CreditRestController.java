package net.riyad.creditservice.controllers;

import jakarta.validation.Valid;
import net.riyad.creditservice.dto.CreateCreditRequest;
import net.riyad.creditservice.dto.CreditRequestResponse;
import net.riyad.creditservice.dto.DashboardResponse;
import net.riyad.creditservice.dto.DecisionRequest;
import net.riyad.creditservice.dto.LinkCodeResponse;
import net.riyad.creditservice.entities.Channel;
import net.riyad.creditservice.entities.CreditRequest;
import net.riyad.creditservice.entities.TelegramLinkCode;
import net.riyad.creditservice.service.CreditService;
import net.riyad.creditservice.service.TelegramService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credits")
public class CreditRestController {

    private final CreditService creditService;
    private final TelegramService telegramService;

    public CreditRestController(CreditService creditService, TelegramService telegramService) {
        this.creditService = creditService;
        this.telegramService = telegramService;
    }

    /** Depot d'une demande depuis Angular (client authentifie). */
    @PostMapping
    public ResponseEntity<CreditRequestResponse> create(@Valid @RequestBody CreateCreditRequest body,
                                                        @AuthenticationPrincipal Jwt jwt) {
        Long customerId = customerId(jwt);
        String username = jwt.getClaimAsString("preferred_username");
        CreditRequest created = creditService.create(customerId, username, body.amount(),
                body.durationMonths(), Channel.ANGULAR);
        return ResponseEntity.status(HttpStatus.CREATED).body(CreditRequestResponse.from(created));
    }

    /** Demandes du client connecte uniquement. */
    @GetMapping("/my")
    public List<CreditRequestResponse> myRequests(@AuthenticationPrincipal Jwt jwt) {
        return creditService.getMyRequests(customerId(jwt)).stream()
                .map(CreditRequestResponse::from).toList();
    }

    /** Toutes les demandes (conseiller). */
    @GetMapping
    public List<CreditRequestResponse> allRequests() {
        return creditService.getAllRequests().stream()
                .map(CreditRequestResponse::from).toList();
    }

    /** Detail d'une demande : son proprietaire ou un conseiller. */
    @GetMapping("/{reference}")
    public CreditRequestResponse byReference(@PathVariable String reference,
                                             @AuthenticationPrincipal Jwt jwt) {
        return CreditRequestResponse.from(
                creditService.getByReference(reference, customerId(jwt), isAdvisor(jwt)));
    }

    /** Decision du conseiller : ACCEPTED ou REFUSED avec motif. */
    @PostMapping("/{reference}/decision")
    public CreditRequestResponse decide(@PathVariable String reference,
                                        @Valid @RequestBody DecisionRequest body,
                                        @AuthenticationPrincipal Jwt jwt) {
        String advisor = jwt.getClaimAsString("preferred_username");
        return CreditRequestResponse.from(creditService.decide(reference, body, advisor));
    }

    /** Tableau de bord conseiller avec filtre sur la periode de depot. */
    @GetMapping("/dashboard")
    public DashboardResponse dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return creditService.dashboard(from, to);
    }

    /** Genere un code de liaison Telegram pour le client connecte. */
    @PostMapping("/telegram/link-code")
    public LinkCodeResponse linkCode(@AuthenticationPrincipal Jwt jwt) {
        TelegramLinkCode code = telegramService.generateLinkCode(customerId(jwt),
                jwt.getClaimAsString("preferred_username"));
        return new LinkCodeResponse(code.getCode(), code.getExpiresAt(),
                "Envoyez /link " + code.getCode() + " au bot Telegram dans les 10 minutes.");
    }

    private Long customerId(Jwt jwt) {
        Object claim = jwt.getClaim("customerId");
        if (claim == null) {
            throw new AccessDeniedException("Profil client non lie (claim customerId absent)");
        }
        try {
            return Long.valueOf(String.valueOf(claim));
        } catch (NumberFormatException e) {
            throw new AccessDeniedException("Identifiant client invalide dans le jeton");
        }
    }

    private boolean isAdvisor(Jwt jwt) {
        return hasRole(jwt, "ADVISOR");
    }

    @SuppressWarnings("unchecked")
    private boolean hasRole(Jwt jwt, String role) {
        Object realmAccess = jwt.getClaim("realm_access");
        if (realmAccess instanceof java.util.Map<?, ?> map) {
            Object roles = map.get("roles");
            if (roles instanceof java.util.Collection<?> collection) {
                return collection.stream().anyMatch(r -> role.equals(String.valueOf(r)));
            }
        }
        return false;
    }
}
