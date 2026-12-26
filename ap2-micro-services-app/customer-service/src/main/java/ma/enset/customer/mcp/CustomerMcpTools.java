package ma.enset.customer.mcp;

import lombok.RequiredArgsConstructor;
import ma.enset.customer.entities.Customer;
import ma.enset.customer.repository.CustomerRepository;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP du service clients : chaque méthode @Tool devient un outil qu'un agent IA peut appeler.
 */
@Component
@RequiredArgsConstructor
public class CustomerMcpTools {

    private final CustomerRepository customerRepository;

    @Tool(name = "listCustomers", description = "Liste tous les clients avec leur identifiant, leur nom et leur e-mail")
    public List<Customer> listCustomers() {
        return customerRepository.findAll();
    }

    @Tool(name = "getCustomerById", description = "Retourne un client à partir de son identifiant numérique, ou rien s'il n'existe pas")
    public Customer getCustomerById(@ToolParam(description = "Identifiant numérique du client") Long id) {
        return customerRepository.findById(id).orElse(null);
    }

    @Tool(name = "searchCustomersByName", description = "Recherche les clients dont le nom contient le texte donné (sans tenir compte de la casse)")
    public List<Customer> searchCustomersByName(@ToolParam(description = "Texte à chercher dans le nom") String name) {
        return customerRepository.findByNameContainingIgnoreCase(name);
    }

    @Configuration
    static class Registration {
        @Bean
        ToolCallbackProvider customerToolCallbacks(CustomerMcpTools tools) {
            return MethodToolCallbackProvider.builder().toolObjects(tools).build();
        }
    }
}
