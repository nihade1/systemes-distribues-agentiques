package ma.enset.agent;

import ma.enset.agent.clients.MessageChunker;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MessageChunkerTest {

    @Test
    void shortTextIsKeptWhole() {
        assertThat(MessageChunker.split("Bonjour", 2000)).containsExactly("Bonjour");
    }

    @Test
    void emptyOrNullTextGivesNoMessage() {
        assertThat(MessageChunker.split(null, 10)).isEmpty();
        assertThat(MessageChunker.split("   ", 10)).isEmpty();
    }

    @Test
    void longTextIsCutOnLineBreaksFirst() {
        List<String> chunks = MessageChunker.split("ligne une\nligne deux\nligne trois", 21);
        assertThat(chunks).containsExactly("ligne une\nligne deux", "ligne trois");
    }

    @Test
    void fallsBackToSpacesThenToAHardCut() {
        assertThat(MessageChunker.split("un deux trois quatre", 9)).containsExactly("un deux", "trois", "quatre");
        assertThat(MessageChunker.split("abcdefghij", 4)).containsExactly("abcd", "efgh", "ij");
    }

    @Test
    void everyChunkFitsAndNoCharacterIsLost() {
        String text = "Facture 1 : Salma Idrissi, total 16000 MAD. ".repeat(120);
        List<String> chunks = MessageChunker.split(text, 2000);
        assertThat(chunks).allMatch(chunk -> chunk.length() <= 2000 && !chunk.isEmpty());
        assertThat(String.join(" ", chunks).replaceAll("\\s+", " ")).isEqualTo(text.strip().replaceAll("\\s+", " "));
    }

    @Test
    void rejectsNonPositiveLimit() {
        assertThatThrownBy(() -> MessageChunker.split("abc", 0)).isInstanceOf(IllegalArgumentException.class);
    }
}
