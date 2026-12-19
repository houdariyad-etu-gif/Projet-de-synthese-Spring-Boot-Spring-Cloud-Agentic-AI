package net.riyad.ebankbot.agents;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;
import java.util.Set;

@Service
public class EbankAIAgent {

    /** Outils credit reserves au flux Telegram deterministe, jamais exposes au LLM. */
    private static final Set<String> RESERVED_CREDIT_TOOLS =
            Set.of("linkTelegramAccount", "submitCreditRequest");

    private final ChatClient chatClient;

    public EbankAIAgent(ChatClient.Builder chatClientBuilder,
                        ToolCallbackProvider tools) {
        List<ToolCallback> allowed = Arrays.stream(tools.getToolCallbacks())
                .filter(tc -> !RESERVED_CREDIT_TOOLS.contains(tc.getToolDefinition().name()))
                .toList();
        this.chatClient = chatClientBuilder
                .defaultSystem("""
                    Tu es un assistant bancaire.
                    Utilise les outils pour répondre de manière concise.
                    Quand tu génères des tableaux, utilise la syntaxe Markdown standard.
                    """)
                .defaultTools(ToolCallbackProvider.from(allowed))
                .build();
    }

    public String chat(String query) {
        return chatClient.prompt()
                .user(query)
                .call()
                .content();
    }

    public Flux<String> chatStream(String query) {
        return chatClient.prompt()
                .user(query)
                .stream()
                .content();
    }
}
