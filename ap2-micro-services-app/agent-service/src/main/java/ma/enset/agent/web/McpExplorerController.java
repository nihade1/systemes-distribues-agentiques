package ma.enset.agent.web;

import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

/**
 * Explorateur MCP : liste les outils découverts auprès des micro-services et permet d'en appeler un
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

    /** Corps : les arguments de l'outil en JSON, par exemple {"id": 1}. */
    @PostMapping(value = "/{name}", produces = "application/json")
    public ResponseEntity<String> call(@PathVariable String name, @RequestBody(required = false) String arguments) {
        return callbacks().stream()
                .filter(tool -> tool.getToolDefinition().name().equals(name))
                .findFirst()
                .map(tool -> ResponseEntity.ok(tool.call(arguments == null || arguments.isBlank() ? "{}" : arguments)))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    private List<ToolCallback> callbacks() {
        return providers.stream().flatMap(provider -> Arrays.stream(provider.getToolCallbacks())).toList();
    }
}
