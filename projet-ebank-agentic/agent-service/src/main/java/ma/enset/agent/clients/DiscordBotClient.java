package ma.enset.agent.clients;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import lombok.extern.slf4j.Slf4j;
import ma.enset.agent.agent.AiAgent;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.entities.channel.ChannelType;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnExpression;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Client Discord de l'agent. Créer l'application et son bot sur le portail développeur Discord,
 * activer l'intent « Message Content », inviter le bot sur un serveur, puis définir DISCORD_BOT_TOKEN.
 * Le bot répond en message privé, ou sur un serveur lorsqu'il est mentionné.
 */
@Component
@ConditionalOnExpression("'${discord.bot.token:}' != ''")
@Slf4j
public class DiscordBotClient extends ListenerAdapter {

    private static final int DISCORD_MAX_LENGTH = 2000;

    private final AiAgent aiAgent;
    private final String token;
    private final ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
    private JDA jda;

    public DiscordBotClient(AiAgent aiAgent, @Value("${discord.bot.token}") String token) {
        this.aiAgent = aiAgent;
        this.token = token;
    }

    @PostConstruct
    void start() {
        jda = JDABuilder.createLight(token,
                        GatewayIntent.GUILD_MESSAGES, GatewayIntent.DIRECT_MESSAGES, GatewayIntent.MESSAGE_CONTENT)
                .addEventListeners(this)
                .build();
        log.info("Client Discord demarre");
    }

    @PreDestroy
    void stop() {
        if (jda != null) jda.shutdown();
        executor.shutdown();
    }

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) return;
        boolean direct = event.isFromType(ChannelType.PRIVATE);
        boolean mentioned = event.getMessage().getMentions().isMentioned(event.getJDA().getSelfUser());
        if (!direct && !mentioned) return;

        String question = event.getMessage().getContentDisplay()
                .replace("@" + event.getJDA().getSelfUser().getName(), "").strip();
        if (question.isEmpty()) return;

        // L'appel au modèle est bloquant : on ne le fait pas dans le fil d'événements de JDA
        executor.submit(() -> {
            try {
                event.getChannel().sendTyping().queue();
                String answer = aiAgent.chat("discord-" + event.getChannel().getId(), question);
                MessageChunker.split(answer, DISCORD_MAX_LENGTH)
                        .forEach(chunk -> event.getChannel().sendMessage(chunk).queue());
            } catch (Exception e) {
                log.warn("Echec du traitement d'un message Discord : {}", e.getMessage());
                event.getChannel().sendMessage("Désolé, je n'ai pas pu traiter votre demande.").queue();
            }
        });
    }
}
