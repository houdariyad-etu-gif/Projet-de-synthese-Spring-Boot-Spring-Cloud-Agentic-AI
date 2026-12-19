package net.riyad.ebankbot.telegram;

import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PostConstruct;
import net.riyad.ebankbot.agents.EbankAIAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.bots.TelegramLongPollingBot;
import org.telegram.telegrambots.meta.TelegramBotsApi;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.exceptions.TelegramApiException;
import org.telegram.telegrambots.updatesreceivers.DefaultBotSession;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bot Telegram pour le depot de demandes de credit.
 * Le flux credit est deterministe : le LLM ne peut jamais appeler les outils credit.
 * Aucune demande n'est creee avant une confirmation explicite OUI.
 */
@Component
public class TelegramBot extends TelegramLongPollingBot {

    private static final double MIN_AMOUNT = 100;
    private static final double MAX_AMOUNT = 10_000_000;
    private static final int MIN_MONTHS = 1;
    private static final int MAX_MONTHS = 360;

    private static final String HELP = """
            Bonjour ! Je suis l'assistant EBank.

            Pour deposer une demande de credit :
            1. Connectez-vous dans Angular et generez un code de liaison.
            2. Envoyez /link CODE pour lier ce chat a votre identite EBank.
            3. Envoyez /credit, puis indiquez le montant et la duree.
            4. Confirmez avec OUI. Sans OUI, aucune demande n'est envoyee.

            Commandes : /link CODE, /credit, /annuler
            """;

    private enum Step { NONE, AMOUNT, DURATION, CONFIRM }

    private static final class Session {
        private Step step = Step.NONE;
        private BigDecimal amount;
        private Integer durationMonths;

        private void reset() {
            step = Step.NONE;
            amount = null;
            durationMonths = null;
        }
    }

    private final EbankAIAgent aiAgent;
    private final List<McpSyncClient> mcpClients;
    private final Map<Long, Session> sessions = new ConcurrentHashMap<>();
    private final ObjectMapper objectMapper = new ObjectMapper();

    @Value("${telegram.bot.token:}")
    private String token;

    @Value("${telegram.bot.username:EbankBot}")
    private String username;

    public TelegramBot(EbankAIAgent aiAgent, List<McpSyncClient> mcpClients) {
        this.aiAgent = aiAgent;
        this.mcpClients = mcpClients;
    }

    @PostConstruct
    public void registerTelegramBot() throws TelegramApiException {
        if (token == null || token.isBlank()) {
            return;
        }
        new TelegramBotsApi(DefaultBotSession.class).registerBot(this);
    }

    @Override
    public String getBotUsername() {
        return username;
    }

    @Override
    public String getBotToken() {
        return token;
    }

    @Override
    public void onUpdateReceived(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) {
            return;
        }
        String chatId = update.getMessage().getChatId().toString();
        long chatKey = update.getMessage().getChatId();
        String text = update.getMessage().getText().trim();
        if (text.isEmpty()) {
            return;
        }
        Session session = sessions.computeIfAbsent(chatKey, k -> new Session());
        String reply;
        try {
            synchronized (session) {
                reply = handle(chatId, session, text);
            }
        } catch (RuntimeException e) {
            session.reset();
            reply = "Le service credit est temporairement indisponible. Reessayez plus tard.";
        }
        try {
            execute(new SendMessage(chatId, reply));
        } catch (TelegramApiException e) {
            throw new IllegalStateException("Unable to send Telegram response", e);
        }
    }

    private String handle(String chatId, Session session, String text) {
        if (text.startsWith("/")) {
            String[] parts = text.split("\s+", 2);
            String cmd = parts[0].toLowerCase(Locale.ROOT);
            String arg = parts.length > 1 ? parts[1].trim() : "";
            switch (cmd) {
                case "/start", "/help" -> {
                    session.reset();
                    return HELP;
                }
                case "/annuler" -> {
                    session.reset();
                    return "Operation annulee. Aucune demande n'a ete envoyee.";
                }
                case "/link" -> {
                    session.reset();
                    return link(chatId, arg);
                }
                case "/credit" -> {
                    session.reset();
                    session.step = Step.AMOUNT;
                    return "Quel est le montant du credit en MAD ? (minimum 100 MAD)\nEnvoyez /annuler pour annuler.";
                }
                default -> {
                    return "Commande inconnue.\n\n" + HELP;
                }
            }
        }
        return switch (session.step) {
            case AMOUNT -> onAmount(session, text);
            case DURATION -> onDuration(session, text);
            case CONFIRM -> onConfirm(chatId, session, text);
            case NONE -> freeChat(text);
        };
    }

    private String onAmount(Session session, String text) {
        BigDecimal amount = parseAmount(text);
        if (amount == null) {
            return "Montant invalide. Envoyez un nombre en MAD (exemple : 5000).";
        }
        if (amount.compareTo(BigDecimal.valueOf(MIN_AMOUNT)) < 0
                || amount.compareTo(BigDecimal.valueOf(MAX_AMOUNT)) > 0) {
            return "Le montant doit etre entre 100 et 10 000 000 MAD. Reessayez.";
        }
        session.amount = amount.setScale(2, RoundingMode.HALF_UP);
        session.step = Step.DURATION;
        return "Sur combien de mois ? (entre 1 et 360)";
    }

    private String onDuration(Session session, String text) {
        Integer months = parseMonths(text);
        if (months == null || months < MIN_MONTHS || months > MAX_MONTHS) {
            return "Duree invalide. Envoyez un nombre de mois entre 1 et 360.";
        }
        session.durationMonths = months;
        session.step = Step.CONFIRM;
        return "Recapitulatif de votre demande de credit :\n"
                + "- Montant : " + session.amount.toPlainString() + " MAD\n"
                + "- Duree : " + months + " mois\n\n"
                + "Repondez OUI pour confirmer l'envoi, ou NON pour annuler.";
    }

    private String onConfirm(String chatId, Session session, String text) {
        String answer = text.trim().toLowerCase(Locale.ROOT);
        if (answer.equals("oui")) {
            BigDecimal amount = session.amount;
            Integer months = session.durationMonths;
            session.reset();
            return submit(chatId, amount, months);
        }
        if (answer.equals("non") || answer.equals("/annuler")) {
            session.reset();
            return "Demande annulee. Aucune demande n'a ete envoyee.";
        }
        return "Repondez OUI pour confirmer ou NON pour annuler. Aucune demande n'est envoyee sans OUI.";
    }

    private String link(String chatId, String code) {
        if (code.isBlank()) {
            return "Utilisez /link CODE avec le code de liaison affiche dans Angular.";
        }
        JsonNode result = callTool("linkTelegramAccount",
                Map.of("chatId", chatId, "linkCode", code.toUpperCase(Locale.ROOT)));
        if (result != null && result.path("ok").asBoolean(false)) {
            return "Compte Telegram lie a l'identite EBank " + result.path("username").asString("") + ".\n"
                    + "Envoyez /credit pour deposer une demande de credit.";
        }
        return resultMessage(result, "Code de liaison invalide.");
    }

    private String submit(String chatId, BigDecimal amount, Integer months) {
        JsonNode result = callTool("submitCreditRequest",
                Map.of("chatId", chatId, "amount", amount.doubleValue(), "durationMonths", months));
        if (result != null && result.path("ok").asBoolean(false)) {
            return "Votre demande de credit " + result.path("reference").asString("") + " est enregistree.\n"
                    + "Statut : " + result.path("status").asString("PENDING") + ".\n"
                    + "Suivez son statut dans Angular.";
        }
        return resultMessage(result, "La demande n'a pas pu etre envoyee.");
    }

    private String resultMessage(JsonNode result, String fallback) {
        if (result != null) {
            String message = result.path("message").asString("");
            if (message.isBlank()) {
                message = result.path("error").asString("");
            }
            if (!message.isBlank()) {
                return message;
            }
        }
        return fallback;
    }

    private JsonNode callTool(String toolName, Map<String, Object> arguments) {
        McpSyncClient client = creditClient();
        if (client == null) {
            return null;
        }
        McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(toolName, arguments));
        String text = "";
        if (result != null && result.content() != null) {
            for (McpSchema.Content content : result.content()) {
                if (content instanceof McpSchema.TextContent textContent) {
                    text = textContent.text();
                    break;
                }
            }
        }
        if (text == null || text.isBlank()) {
            return null;
        }
        try {
            return objectMapper.readTree(text);
        } catch (RuntimeException e) {
            return null;
        }
    }

    private McpSyncClient creditClient() {
        for (McpSyncClient client : mcpClients) {
            McpSchema.Implementation info = client.getClientInfo();
            if (info == null) {
                continue;
            }
            String name = info.name() == null ? "" : info.name().toLowerCase(Locale.ROOT);
            String title = info.title() == null ? "" : info.title().toLowerCase(Locale.ROOT);
            if (name.contains("credit") || title.contains("credit")) {
                return client;
            }
        }
        return null;
    }

    private String freeChat(String text) {
        try {
            return aiAgent.chat(text);
        } catch (RuntimeException e) {
            return "Le service IA est temporairement indisponible.\n\n" + HELP;
        }
    }

    private BigDecimal parseAmount(String text) {
        String cleaned = text.trim().toLowerCase(Locale.ROOT)
                .replace("mad", "").replace(" ", "").replace(",", ".");
        try {
            return new BigDecimal(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private Integer parseMonths(String text) {
        String cleaned = text.trim().toLowerCase(Locale.ROOT)
                .replace("mois", "").replace(" ", "");
        try {
            return Integer.valueOf(cleaned);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
