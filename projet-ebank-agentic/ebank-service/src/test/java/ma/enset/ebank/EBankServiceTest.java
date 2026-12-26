package ma.enset.ebank;

import ma.enset.ebank.entities.AccountOperation;
import ma.enset.ebank.entities.BankAccount;
import ma.enset.ebank.enums.AccountType;
import ma.enset.ebank.enums.OperationType;
import ma.enset.ebank.exceptions.AccountNotFoundException;
import ma.enset.ebank.exceptions.BusinessRuleException;
import ma.enset.ebank.exceptions.CustomerServiceUnavailableException;
import ma.enset.ebank.feign.CustomerRestClient;
import ma.enset.ebank.model.Customer;
import ma.enset.ebank.repository.AccountOperationRepository;
import ma.enset.ebank.repository.BankAccountRepository;
import ma.enset.ebank.service.EBankService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Le client OpenFeign est remplacé par une doublure : le service bancaire est testé seul.
 */
@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class EBankServiceTest {

    @MockitoBean CustomerRestClient customerRestClient;

    @Autowired EBankService eBankService;
    @Autowired BankAccountRepository accountRepository;
    @Autowired AccountOperationRepository operationRepository;
    @Autowired MockMvc mockMvc;

    private static final Customer SALMA = new Customer(1L, "Salma", "Idrissi", "salma@example.ma");
    private static final Customer YOUSSEF = new Customer(2L, "Youssef", "Alami", "youssef@example.ma");

    @BeforeEach
    void setUp() {
        operationRepository.deleteAll();
        accountRepository.deleteAll();
        when(customerRestClient.getCustomerById(1L)).thenReturn(SALMA);
        when(customerRestClient.getCustomerById(2L)).thenReturn(YOUSSEF);
    }

    private BankAccount account(long customerId, double balance, String currency) {
        return eBankService.openAccount(customerId, balance, currency, AccountType.CURRENT_ACCOUNT);
    }

    private double balanceOf(BankAccount account) {
        return accountRepository.findById(account.getId()).orElseThrow().getBalance();
    }

    // ------------------------------------------------------------------ ouverture de compte

    @Test
    void openingAnAccountRecordsTheInitialDepositAsAnOperation() {
        BankAccount account = eBankService.openAccount(1L, 1500, "mad", AccountType.SAVING_ACCOUNT);

        assertThat(account.getCurrency()).isEqualTo("MAD");
        assertThat(account.getCustomer()).isEqualTo(SALMA);
        assertThat(balanceOf(account)).isEqualTo(1500.0);
        assertThat(eBankService.listOperations(account.getId()))
                .extracting(AccountOperation::getType, AccountOperation::getAmount, AccountOperation::getDescription)
                .containsExactly(org.assertj.core.groups.Tuple.tuple(OperationType.CREDIT, 1500.0, "Versement initial"));
    }

    @Test
    void refusesToOpenAnAccountForAnUnknownCustomerOrWithInvalidData() {
        when(customerRestClient.getCustomerById(99L)).thenReturn(null);

        assertThatThrownBy(() -> account(99L, 10, "MAD")).isInstanceOf(BusinessRuleException.class)
                .hasMessage("Client introuvable : 99");
        assertThatThrownBy(() -> account(1L, -1, "MAD")).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> account(1L, 10, " ")).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> eBankService.openAccount(1L, 10, "MAD", null)).isInstanceOf(BusinessRuleException.class);
        assertThat(accountRepository.count()).isZero();
    }

    @Test
    void refusesToOpenAnAccountOnAFallbackAnswerFromCustomerService() {
        when(customerRestClient.getCustomerById(1L)).thenReturn(Customer.unavailable(1L));

        assertThatThrownBy(() -> account(1L, 10, "MAD")).isInstanceOf(CustomerServiceUnavailableException.class);
        assertThat(accountRepository.count()).isZero();
    }

    // ------------------------------------------------------------------ crédit / débit

    @Test
    void creditAndDebitMoveTheBalanceAndAreRecorded() {
        BankAccount account = account(1L, 1000, "MAD");

        eBankService.credit(account.getId(), 500, "Salaire");
        eBankService.debit(account.getId(), 200, null);

        assertThat(balanceOf(account)).isEqualTo(1300.0);
        assertThat(eBankService.listOperations(account.getId()))
                .extracting(AccountOperation::getDescription)
                .containsExactly("Retrait", "Salaire", "Versement initial"); // la plus récente d'abord
    }

    @Test
    void refusesOverdraftAndNonPositiveAmountsWithoutTouchingTheBalance() {
        BankAccount account = account(1L, 1000, "MAD");

        assertThatThrownBy(() -> eBankService.debit(account.getId(), 1000.01, null))
                .isInstanceOf(BusinessRuleException.class).hasMessage("Solde insuffisant : 1000.0 MAD");
        assertThatThrownBy(() -> eBankService.credit(account.getId(), 0, null)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> eBankService.debit(account.getId(), -5, null)).isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> eBankService.credit(account.getId(), Double.NaN, null)).isInstanceOf(BusinessRuleException.class);

        assertThat(balanceOf(account)).isEqualTo(1000.0);
        assertThat(eBankService.listOperations(account.getId())).hasSize(1);
    }

    @Test
    void debitOfTheExactBalanceIsAllowed() {
        BankAccount account = account(1L, 1000, "MAD");

        eBankService.debit(account.getId(), 1000, null);

        assertThat(balanceOf(account)).isZero();
    }

    // ------------------------------------------------------------------ virement

    @Test
    void transferMovesMoneyBetweenTwoAccounts() {
        BankAccount source = account(1L, 1000, "MAD");
        BankAccount destination = account(2L, 50, "MAD");

        eBankService.transfer(source.getId(), destination.getId(), 300);

        assertThat(balanceOf(source)).isEqualTo(700.0);
        assertThat(balanceOf(destination)).isEqualTo(350.0);
    }

    @Test
    void failedTransferLeavesBothAccountsUntouched() {
        BankAccount source = account(1L, 1000, "MAD");
        BankAccount destination = account(2L, 50, "MAD");
        BankAccount euros = account(2L, 50, "EUR");

        assertThatThrownBy(() -> eBankService.transfer(source.getId(), destination.getId(), 5000))
                .isInstanceOf(BusinessRuleException.class);
        assertThatThrownBy(() -> eBankService.transfer(source.getId(), "inconnu", 10))
                .isInstanceOf(AccountNotFoundException.class);
        assertThatThrownBy(() -> eBankService.transfer(source.getId(), euros.getId(), 10))
                .isInstanceOf(BusinessRuleException.class).hasMessageContaining("devises différentes");
        assertThatThrownBy(() -> eBankService.transfer(source.getId(), source.getId(), 10))
                .isInstanceOf(BusinessRuleException.class);

        assertThat(balanceOf(source)).isEqualTo(1000.0);
        assertThat(balanceOf(destination)).isEqualTo(50.0);
        assertThat(balanceOf(euros)).isEqualTo(50.0);
    }

    // ------------------------------------------------------------------ consultation

    @Test
    void listingAccountsAsksCustomerServiceOnlyOncePerCustomer() {
        account(1L, 10, "MAD");
        account(1L, 20, "MAD");
        account(2L, 30, "MAD");
        org.mockito.Mockito.clearInvocations(customerRestClient);

        List<BankAccount> accounts = eBankService.listAccounts(null);

        assertThat(accounts).extracting(a -> a.getCustomer().lastName()).containsExactlyInAnyOrder("Idrissi", "Idrissi", "Alami");
        verify(customerRestClient, times(1)).getCustomerById(1L);
        verify(customerRestClient, times(1)).getCustomerById(2L);
        assertThat(eBankService.listAccounts(2L)).hasSize(1);
    }

    @Test
    void restApiExposesAccountsOperationsAndErrors() throws Exception {
        BankAccount account = account(1L, 1000, "MAD");

        mockMvc.perform(get("/accounts/{id}", account.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.customer.firstName").value("Salma"));
        mockMvc.perform(post("/accounts/{id}/debit", account.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 5000}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").value("Solde insuffisant : 1000.0 MAD"));
        mockMvc.perform(post("/accounts/{id}/credit", account.getId()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\": 250, \"description\": \"Dépôt\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("CREDIT"));
        mockMvc.perform(get("/accounts/{id}/operations", account.getId()))
                .andExpect(jsonPath("$[0].description").value("Dépôt"));
        mockMvc.perform(get("/accounts/inconnu")).andExpect(status().isNotFound());
        mockMvc.perform(post("/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\": 2, \"initialBalance\": 100, \"currency\": \"MAD\", \"type\": \"SAVING_ACCOUNT\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.customer.lastName").value("Alami"));
    }

    @Test
    void accountIsStillReadableWhenCustomerServiceAnswersWithItsFallback() throws Exception {
        BankAccount account = account(1L, 1000, "MAD");
        when(customerRestClient.getCustomerById(1L)).thenReturn(Customer.unavailable(1L));

        mockMvc.perform(get("/accounts/{id}", account.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(1000.0))
                .andExpect(jsonPath("$.customer.lastName").value("indisponible"));
        mockMvc.perform(post("/accounts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"customerId\": 1, \"initialBalance\": 100, \"currency\": \"MAD\", \"type\": \"SAVING_ACCOUNT\"}"))
                .andExpect(status().isServiceUnavailable());
    }
}
