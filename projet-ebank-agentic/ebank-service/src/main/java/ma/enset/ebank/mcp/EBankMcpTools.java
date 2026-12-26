package ma.enset.ebank.mcp;

import lombok.RequiredArgsConstructor;
import ma.enset.ebank.entities.AccountOperation;
import ma.enset.ebank.entities.BankAccount;
import ma.enset.ebank.service.EBankService;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Outils MCP du service bancaire : consultation des comptes et exécution d'opérations.
 * Une règle métier violée (solde insuffisant, compte inconnu…) remonte à l'agent comme une erreur d'outil.
 */
@Component
@RequiredArgsConstructor
public class EBankMcpTools {

    private final EBankService eBankService;

    @Tool(name = "listAccounts", description = "Liste tous les comptes bancaires avec leur solde, devise, type et client titulaire")
    public List<BankAccount> listAccounts() {
        return eBankService.listAccounts(null);
    }

    @Tool(name = "listAccountsOfCustomer", description = "Liste les comptes bancaires d'un client à partir de l'identifiant numérique du client")
    public List<BankAccount> listAccountsOfCustomer(@ToolParam(description = "Identifiant numérique du client") Long customerId) {
        return eBankService.listAccounts(customerId);
    }

    @Tool(name = "getAccount", description = "Retourne un compte bancaire (solde, devise, type, client titulaire) à partir de son identifiant")
    public BankAccount getAccount(@ToolParam(description = "Identifiant du compte (UUID)") String accountId) {
        return eBankService.getAccount(accountId);
    }

    @Tool(name = "listAccountOperations", description = "Liste les opérations (crédits et débits) d'un compte, de la plus récente à la plus ancienne")
    public List<AccountOperation> listAccountOperations(@ToolParam(description = "Identifiant du compte (UUID)") String accountId) {
        return eBankService.listOperations(accountId);
    }

    @Tool(name = "creditAccount", description = "Crédite un compte : ajoute le montant au solde et enregistre l'opération")
    public AccountOperation creditAccount(@ToolParam(description = "Identifiant du compte (UUID)") String accountId,
                                          @ToolParam(description = "Montant à créditer, strictement positif") double amount,
                                          @ToolParam(description = "Libellé de l'opération", required = false) String description) {
        return eBankService.credit(accountId, amount, description);
    }

    @Tool(name = "debitAccount", description = "Débite un compte : retire le montant du solde si celui-ci est suffisant et enregistre l'opération")
    public AccountOperation debitAccount(@ToolParam(description = "Identifiant du compte (UUID)") String accountId,
                                         @ToolParam(description = "Montant à débiter, strictement positif") double amount,
                                         @ToolParam(description = "Libellé de l'opération", required = false) String description) {
        return eBankService.debit(accountId, amount, description);
    }

    @Tool(name = "transfer", description = "Effectue un virement entre deux comptes de même devise ; retourne le compte source mis à jour")
    public BankAccount transfer(@ToolParam(description = "Identifiant du compte à débiter (UUID)") String sourceAccountId,
                                @ToolParam(description = "Identifiant du compte à créditer (UUID)") String destinationAccountId,
                                @ToolParam(description = "Montant du virement, strictement positif") double amount) {
        eBankService.transfer(sourceAccountId, destinationAccountId, amount);
        return eBankService.getAccount(sourceAccountId);
    }

    @Configuration
    static class Registration {
        @Bean
        ToolCallbackProvider eBankToolCallbacks(EBankMcpTools tools) {
            return MethodToolCallbackProvider.builder().toolObjects(tools).build();
        }
    }
}
