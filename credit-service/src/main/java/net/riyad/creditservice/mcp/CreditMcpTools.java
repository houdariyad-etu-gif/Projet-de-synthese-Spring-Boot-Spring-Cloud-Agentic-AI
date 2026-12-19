package net.riyad.creditservice.mcp;

import net.riyad.creditservice.service.TelegramService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Service;

/**
 * Outils MCP exposes par le microservice credit au chatbot Telegram.
 * Le chat Telegram est relie a une identite EBank verifiee (code genere dans Angular).
 */
@Service
public class CreditMcpTools {

    private final TelegramService telegramService;

    public CreditMcpTools(TelegramService telegramService) {
        this.telegramService = telegramService;
    }

    @McpTool(description = "Lier un compte Telegram a une identite EBank avec un code de liaison genere dans Angular")
    public String linkTelegramAccount(
            @McpToolParam(description = "Identifiant du chat Telegram") String chatId,
            @McpToolParam(description = "Code de liaison genere dans Angular") String linkCode) {
        return telegramService.linkTelegramAccount(chatId, linkCode);
    }

    @McpTool(description = "Enregistrer une demande de credit confirmee par le client Telegram. Retourne la reference de la demande.")
    public String submitCreditRequest(
            @McpToolParam(description = "Identifiant du chat Telegram") String chatId,
            @McpToolParam(description = "Montant du credit en MAD") double amount,
            @McpToolParam(description = "Duree du credit en mois") int durationMonths) {
        return telegramService.submitCreditRequest(chatId, amount, durationMonths);
    }
}
