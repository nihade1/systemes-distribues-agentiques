package ma.enset.billing.mcp;

import lombok.RequiredArgsConstructor;
import ma.enset.billing.entities.Bill;
import ma.enset.billing.service.BillingService;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP du service de facturation. Les factures retournées contiennent déjà
 * le client et les produits (récupérés via OpenFeign) ainsi que le total.
 */
@Component
@RequiredArgsConstructor
public class BillingMcpTools {

    private final BillingService billingService;

    @Tool(name = "listBills", description = "Liste toutes les factures avec leur client, leurs lignes de produits et leur total")
    public List<Bill> listBills() {
        return billingService.getBills();
    }

    @Tool(name = "getBillById", description = "Retourne une facture complète (client, produits, total) à partir de son identifiant numérique, ou rien si elle n'existe pas")
    public Bill getBillById(@ToolParam(description = "Identifiant numérique de la facture") Long id) {
        return billingService.getBill(id).orElse(null);
    }

    @Tool(name = "listBillsOfCustomer", description = "Liste les factures d'un client à partir de l'identifiant numérique du client")
    public List<Bill> listBillsOfCustomer(@ToolParam(description = "Identifiant numérique du client") Long customerId) {
        return billingService.getBillsOfCustomer(customerId);
    }

    @Configuration
    static class Registration {
        @Bean
        ToolCallbackProvider billingToolCallbacks(BillingMcpTools tools) {
            return MethodToolCallbackProvider.builder().toolObjects(tools).build();
        }
    }
}
