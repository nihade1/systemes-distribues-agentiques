package ma.enset.agent.web;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.agent.agent.AiAgent;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Client REST du chatbot (test avec Postman, curl ou le client Angular).
 */
@RestController
@RequiredArgsConstructor
@Slf4j
public class ChatRestController {

    private final AiAgent aiAgent;

    public record ChatRequest(String conversationId, String message) {
    }

    public record ChatResponse(String conversationId, String answer) {
    }

    @GetMapping("/chat")
    public ChatResponse chat(@RequestParam String query,
                             @RequestParam(defaultValue = "rest") String conversationId) {
        return new ChatResponse(conversationId, aiAgent.chat(conversationId, query));
    }

    @PostMapping("/chat")
    public ChatResponse chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            throw new IllegalArgumentException("Le message est obligatoire");
        }
        String conversationId = request.conversationId() == null || request.conversationId().isBlank()
                ? "rest" : request.conversationId();
        return new ChatResponse(conversationId, aiAgent.chat(conversationId, request.message()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> badRequest(IllegalArgumentException e) {
        return Map.of("error", e.getMessage());
    }

    /** Clé absente ou invalide, modèle injoignable, quota dépassé… */
    @ExceptionHandler(Exception.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> modelUnavailable(Exception e) {
        log.warn("Echec de l'appel au modele de langage : {}", e.getMessage());
        return Map.of("error", "Le modèle de langage n'a pas pu répondre. Vérifiez la variable OPENAI_API_KEY "
                + "et le nom du modèle (OPENAI_MODEL).");
    }
}
