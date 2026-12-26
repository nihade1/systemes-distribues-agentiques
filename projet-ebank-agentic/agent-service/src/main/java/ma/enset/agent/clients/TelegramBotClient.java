package ma.enset.agent.clients;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import ma.enset.agent.agent.AiAgent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;
import org.telegram.telegrambots.client.okhttp.OkHttpTelegramClient;
import org.telegram.telegrambots.longpolling.TelegramBotsLongPollingApplication;
import org.telegram.telegrambots.longpolling.util.LongPollingSingleThreadUpdateConsumer;
import org.telegram.telegrambots.meta.api.methods.ActionType;
import org.telegram.telegrambots.meta.api.methods.send.SendChatAction;
import org.telegram.telegrambots.meta.api.methods.send.SendMessage;
import org.telegram.telegrambots.meta.api.objects.Update;
import org.telegram.telegrambots.meta.generics.TelegramClient;

/**
 * Client Telegram de l'agent. Créer le bot avec @BotFather puis définir TELEGRAM_BOT_TOKEN.
 */
@Component
@ConditionalOnExpression("'${telegram.bot.token:}' != ''")
@Slf4j
public class TelegramBotClient implements LongPollingSingleThreadUpdateConsumer {

    private static final int TELEGRAM_MAX_LENGTH = 4096;

    private final AiAgent aiAgent;
    private final String token;
    private final TelegramClient telegramClient;
    private TelegramBotsLongPollingApplication application;

    public TelegramBotClient(AiAgent aiAgent, @Value("${telegram.bot.token}") String token) {
        this.aiAgent = aiAgent;
        this.token = token;
        this.telegramClient = new OkHttpTelegramClient(token);
    }

    @PostConstruct
    void start() throws Exception {
        application = new TelegramBotsLongPollingApplication();
        application.registerBot(token, this);
        log.info("Client Telegram demarre");
    }

    @PreDestroy
    void stop() throws Exception {
        if (application != null) application.close();
    }

    @Override
    public void consume(Update update) {
        if (!update.hasMessage() || !update.getMessage().hasText()) return;
        String chatId = String.valueOf(update.getMessage().getChatId());
        String text = update.getMessage().getText();
        try {
            telegramClient.execute(SendChatAction.builder().chatId(chatId).action(ActionType.TYPING.toString()).build());
            String answer = text.startsWith("/start")
                    ? "Bonjour ! Posez-moi une question sur les clients, les produits ou les factures."
                    : aiAgent.chat("telegram-" + chatId, text);
            for (String chunk : MessageChunker.split(answer, TELEGRAM_MAX_LENGTH)) {
                telegramClient.execute(SendMessage.builder().chatId(chatId).text(chunk).build());
            }
        } catch (Exception e) {
            log.warn("Echec du traitement d'un message Telegram : {}", e.getMessage());
            try {
                telegramClient.execute(SendMessage.builder().chatId(chatId)
                        .text("Désolé, je n'ai pas pu traiter votre demande.").build());
            } catch (Exception ignored) {
                // rien de plus à faire si Telegram est injoignable
            }
        }
    }
}
