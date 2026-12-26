package ma.enset.escqrs;

import ma.enset.escqrs.commands.commands.AddAccountCommand;
import ma.enset.escqrs.commands.commands.CreditAccountCommand;
import ma.enset.escqrs.commands.commands.DebitAccountCommand;
import ma.enset.escqrs.commands.commands.UpdateAccountStatusCommand;
import ma.enset.escqrs.enums.AccountStatus;
import ma.enset.escqrs.enums.OperationType;
import ma.enset.escqrs.events.AccountActivatedEvent;
import ma.enset.escqrs.events.AccountCreatedEvent;
import ma.enset.escqrs.events.AccountCreditedEvent;
import ma.enset.escqrs.events.AccountDebitedEvent;
import ma.enset.escqrs.events.AccountStatusUpdatedEvent;
import ma.enset.escqrs.exceptions.CommandError;
import ma.enset.escqrs.query.dto.AccountDTO;
import ma.enset.escqrs.query.dto.AccountListDTO;
import ma.enset.escqrs.query.dto.AccountOperationDTO;
import ma.enset.escqrs.query.dto.AccountOperationListDTO;
import ma.enset.escqrs.query.dto.AccountStatementResponseDTO;
import ma.enset.escqrs.query.queries.GetAccountStatementQuery;
import ma.enset.escqrs.query.queries.GetAllAccountsQuery;
import ma.enset.escqrs.query.queries.WatchEventQuery;
import org.axonframework.serialization.SerializedObject;
import org.axonframework.serialization.Serializer;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import java.time.Instant;
import java.util.List;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Avec Axon Server, commandes, événements, requêtes et réponses voyagent en JSON.
 * Ce test vérifie que chaque message survit à un aller-retour par les sérialiseurs configurés
 * (ce que les tests « en mémoire » ne voient pas, car rien n'y est sérialisé).
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles("local")
class MessageSerializationTest {

    @Autowired @Qualifier("messageSerializer") Serializer messageSerializer;
    @Autowired @Qualifier("eventSerializer") Serializer eventSerializer;

    static Stream<Object> messages() {
        Instant now = Instant.parse("2026-12-25T10:15:30Z");
        AccountDTO account = new AccountDTO("c1", 1300, now, AccountStatus.ACTIVATED, "MAD");
        AccountOperationDTO credit = new AccountOperationDTO(1L, "c1", now, 500, OperationType.CREDIT, "MAD");
        AccountOperationDTO debit = new AccountOperationDTO(2L, "c1", now, 200, OperationType.DEBIT, "MAD");
        return Stream.of(
                new AddAccountCommand("c1", 1000, "MAD"),
                new CreditAccountCommand("c1", 500, "MAD"),
                new DebitAccountCommand("c1", 200, null),
                new UpdateAccountStatusCommand("c1", AccountStatus.SUSPENDED),
                new AccountCreatedEvent("c1", 1000, "MAD", AccountStatus.CREATED),
                new AccountActivatedEvent("c1", AccountStatus.ACTIVATED),
                new AccountCreditedEvent("c1", 500, "MAD"),
                new AccountDebitedEvent("c1", 200, "MAD"),
                new AccountStatusUpdatedEvent("c1", AccountStatus.BLOCKED),
                new GetAllAccountsQuery(),
                new GetAccountStatementQuery("c1"),
                new WatchEventQuery("c1"),
                account,
                credit,
                new AccountListDTO(List.of(account)),
                new AccountOperationListDTO(List.of(credit, debit)),
                new AccountStatementResponseDTO(account, List.of(credit, debit)),
                CommandError.ACCOUNT_NOT_FOUND);
    }

    @ParameterizedTest
    @MethodSource("messages")
    void survivesARoundTripThroughTheAxonSerializers(Object message) {
        for (Serializer serializer : List.of(messageSerializer, eventSerializer)) {
            SerializedObject<byte[]> serialized = serializer.serialize(message, byte[].class);
            Object restored = serializer.deserialize(serialized);
            assertThat(restored).isEqualTo(message);
        }
    }
}
