package ma.enset.agent.clients;

import java.util.ArrayList;
import java.util.List;

/**
 * Découpe une réponse trop longue pour une messagerie (4096 caractères sur Telegram, 2000 sur Discord),
 * de préférence sur un saut de ligne ou une espace.
 */
public final class MessageChunker {

    private MessageChunker() {
    }

    public static List<String> split(String text, int maxLength) {
        if (maxLength <= 0) throw new IllegalArgumentException("maxLength doit être positif");
        List<String> chunks = new ArrayList<>();
        if (text == null) return chunks;
        String remaining = text.strip();
        while (remaining.length() > maxLength) {
            int cut = remaining.lastIndexOf('\n', maxLength);
            if (cut <= 0) cut = remaining.lastIndexOf(' ', maxLength);
            if (cut <= 0) cut = maxLength;
            chunks.add(remaining.substring(0, cut).stripTrailing());
            remaining = remaining.substring(cut).stripLeading();
        }
        if (!remaining.isEmpty()) chunks.add(remaining);
        return chunks;
    }
}
