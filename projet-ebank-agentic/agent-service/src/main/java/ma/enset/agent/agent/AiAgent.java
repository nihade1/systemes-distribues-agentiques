package ma.enset.agent.agent;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * Agent conversationnel de la banque : un modèle de langage qui décide lui-même d'appeler
 * les outils MCP exposés par customer-service et ebank-service pour répondre ou agir.
 */
@Service
public class AiAgent {

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant d'une banque en ligne composée de micro-services : clients et comptes bancaires.
            Pour toute question sur les clients, les comptes, les soldes ou les opérations, utilise les outils
            mis à ta disposition ; n'invente jamais un client, un compte, un solde ou une opération.
            Les comptes sont identifiés par un UUID : retrouve-le avec les outils (par exemple à partir du nom
            du client) plutôt que de le demander à l'utilisateur.
            Avant d'exécuter un crédit, un débit ou un virement, reformule l'opération (compte, montant, devise)
            et demande une confirmation, sauf si l'utilisateur vient de la donner explicitement.
            Si un outil signale une erreur (solde insuffisant, compte introuvable…), explique-la simplement.
            Si le client d'un compte apparaît comme « indisponible », précise que le service clients est en panne
            mais que les informations du compte restent fiables.
            Réponds dans la langue de l'utilisateur, de façon concise, avec des listes à puces et les montants
            accompagnés de leur devise.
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
