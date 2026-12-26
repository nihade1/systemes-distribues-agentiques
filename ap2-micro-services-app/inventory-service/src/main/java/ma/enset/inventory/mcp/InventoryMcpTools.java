package ma.enset.inventory.mcp;

import lombok.RequiredArgsConstructor;
import ma.enset.inventory.entities.Product;
import ma.enset.inventory.repository.ProductRepository;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP du service d'inventaire.
 */
@Component
@RequiredArgsConstructor
public class InventoryMcpTools {

    private final ProductRepository productRepository;

    @Tool(name = "listProducts", description = "Liste tous les produits du catalogue avec leur identifiant, nom, prix et quantité en stock")
    public List<Product> listProducts() {
        return productRepository.findAll();
    }

    @Tool(name = "getProductById", description = "Retourne un produit à partir de son identifiant (par exemple P-001), ou rien s'il n'existe pas")
    public Product getProductById(@ToolParam(description = "Identifiant du produit, par exemple P-001") String id) {
        return productRepository.findById(id).orElse(null);
    }

    @Tool(name = "listProductsInStock", description = "Liste uniquement les produits disponibles, c'est-à-dire dont la quantité en stock est supérieure à zéro")
    public List<Product> listProductsInStock() {
        return productRepository.findByQuantityGreaterThan(0);
    }

    @Configuration
    static class Registration {
        @Bean
        ToolCallbackProvider inventoryToolCallbacks(InventoryMcpTools tools) {
            return MethodToolCallbackProvider.builder().toolObjects(tools).build();
        }
    }
}
