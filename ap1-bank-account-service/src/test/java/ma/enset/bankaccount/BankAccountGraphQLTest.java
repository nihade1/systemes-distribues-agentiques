package ma.enset.bankaccount;

import ma.enset.bankaccount.entities.BankAccount;
import ma.enset.bankaccount.entities.Customer;
import ma.enset.bankaccount.enums.AccountType;
import ma.enset.bankaccount.repositories.BankAccountRepository;
import ma.enset.bankaccount.repositories.CustomerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.graphql.tester.AutoConfigureGraphQlTester;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.graphql.execution.ErrorType;
import org.springframework.graphql.test.tester.GraphQlTester;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** Tests du web service GraphQL (étape 11). */
@SpringBootTest
@AutoConfigureGraphQlTester
@ActiveProfiles("test")
class BankAccountGraphQLTest {

    @Autowired GraphQlTester graphQlTester;
    @Autowired BankAccountRepository bankAccountRepository;
    @Autowired CustomerRepository customerRepository;

    @Test
    void addsUpdatesQueriesAndDeletesAnAccount() {
        String id = graphQlTester.document("""
                        mutation {
                          addAccount(bankAccount: {balance: 4200, currency: "MAD", type: SAVING_ACCOUNT}) {
                            id createdAt balance currency type
                          }
                        }""")
                .execute()
                .path("addAccount.balance").entity(Double.class).isEqualTo(4200.0)
                .path("addAccount.type").entity(String.class).isEqualTo("SAVING_ACCOUNT")
                .path("addAccount.createdAt").entity(String.class).satisfies(createdAt -> assertThat(Instant.parse(createdAt)).isNotNull())
                .path("addAccount.id").entity(String.class).get();

        graphQlTester.document("""
                        mutation($id: String) {
                          updateAccount(id: $id, bankAccount: {balance: 100}) { id balance currency }
                        }""")
                .variable("id", id)
                .execute()
                .path("updateAccount.balance").entity(Double.class).isEqualTo(100.0)
                .path("updateAccount.currency").entity(String.class).isEqualTo("MAD");

        graphQlTester.document("query($id: String) { bankAccountById(id: $id) { id balance type } }")
                .variable("id", id)
                .execute()
                .path("bankAccountById.id").entity(String.class).isEqualTo(id)
                .path("bankAccountById.balance").entity(Double.class).isEqualTo(100.0);

        graphQlTester.document("mutation($id: String) { deleteAccount(id: $id) }")
                .variable("id", id)
                .execute()
                .path("deleteAccount").entity(Boolean.class).isEqualTo(true);

        assertThat(bankAccountRepository.existsById(id)).isFalse();
    }

    @Test
    void reportsUnknownAccountAsNotFoundError() {
        graphQlTester.document("{ bankAccountById(id: \"inconnu\") { id } }")
                .execute()
                .errors()
                .satisfy(errors -> {
                    assertThat(errors).hasSize(1);
                    assertThat(errors.get(0).getErrorType()).isEqualTo(ErrorType.NOT_FOUND);
                    assertThat(errors.get(0).getMessage()).isEqualTo("Compte introuvable : inconnu");
                });
    }

    @Test
    void navigatesBetweenCustomersAndTheirAccounts() {
        Customer customer = customerRepository.save(Customer.builder().name("Client GraphQL").build());
        for (int i = 1; i <= 2; i++) {
            bankAccountRepository.save(BankAccount.builder()
                    .id(UUID.randomUUID().toString()).createdAt(Instant.now())
                    .balance(1000.0 * i).currency("MAD").type(AccountType.CURRENT_ACCOUNT)
                    .customer(customer).build());
        }

        graphQlTester.document("{ customers { id name bankAccounts { id balance customer { name } } } }")
                .execute()
                .path("customers[?(@.name == 'Client GraphQL')].bankAccounts[*].balance")
                .entityList(Double.class).containsExactly(1000.0, 2000.0)
                .path("customers[?(@.name == 'Client GraphQL')].bankAccounts[*].customer.name")
                .entityList(String.class).containsExactly("Client GraphQL", "Client GraphQL");
    }
}
