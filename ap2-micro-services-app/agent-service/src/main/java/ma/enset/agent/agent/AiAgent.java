package ma.enset.agent.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Agent conversationnel : un modèle de langage qui décide lui-même d'appeler les outils MCP
 * exposés par les micro-services (clients, produits, factures) pour répondre.
 */
@Service
public class AiAgent {

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant d'une application de gestion commerciale composée de micro-services :
            clients, produits (inventaire) et factures.
            Pour toute question portant sur ces données, utilise les outils mis à ta disposition ;
            n'invente jamais un client, un produit, un prix ou une facture.
            Si un outil ne retourne rien, dis-le simplement.
            Réponds dans la langue de l'utilisateur, de façon concise ; présente les listes sous forme de puces
            et les montants avec leur total lorsque c'est utile.
            """;

    private final ChatClient chatClient;

    public AiAgent(ChatClient.Builder builder, List<ToolCallbackProvider> mcpTools, ChatMemory chatMemory) {
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(mcpTools.toArray(ToolCallbackProvider[]::new))
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    /**
     * @param conversationId identifie la conversation : l'agent se souvient des échanges précédents
     *                       d'une même conversation (un chat Telegram, un salon Discord, un onglet web…)
     */
    public String chat(String conversationId, String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, conversationId))
                .call()
                .content();
    }
}
