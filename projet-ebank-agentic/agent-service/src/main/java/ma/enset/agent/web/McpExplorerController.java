package ma.enset.agent.web;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

/**
 * Client MCP de test : liste les outils découverts auprès des micro-services et permet d'en appeler un
 * directement, sans passer par le modèle de langage. Utile pour tester la liaison MCP seule.
 */
@RestController
@RequestMapping("/mcp-tools")
public class McpExplorerController {

    private final List<ToolCallbackProvider> providers;

    public McpExplorerController(List<ToolCallbackProvider> providers) {
        this.providers = providers;
    }

    public record ToolInfo(String name, String description) {
    }

    @GetMapping
    public List<ToolInfo> tools() {
        return callbacks().stream()
                .map(tool -> new ToolInfo(tool.getToolDefinition().name(), tool.getToolDefinition().description()))
                .toList();
    }

    /** Corps : les arguments de l'outil en JSON, par exemple {"customerId": 1}. */
    @PostMapping(value = "/{name}", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<String> call(@PathVariable String name, @RequestBody(required = false) String arguments) {
        Optional<ToolCallback> tool = callbacks().stream()
                .filter(candidate -> candidate.getToolDefinition().name().equals(name))
                .findFirst();
        if (tool.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        try {
            return ResponseEntity.ok(tool.get().call(arguments == null || arguments.isBlank() ? "{}" : arguments));
        } catch (RuntimeException e) {
            // L'outil a signalé une erreur (règle métier violée, compte introuvable…)
            String message = String.valueOf(e.getMessage()).replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", " ");
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_ENTITY).body("{\"toolError\": \"" + message + "\"}");
        }
    }

    private List<ToolCallback> callbacks() {
        return providers.stream().flatMap(provider -> Arrays.stream(provider.getToolCallbacks())).toList();
    }
}
