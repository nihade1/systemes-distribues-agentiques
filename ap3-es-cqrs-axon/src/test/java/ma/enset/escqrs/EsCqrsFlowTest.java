package ma.enset.escqrs;

import com.jayway.jsonpath.JsonPath;
import ma.enset.escqrs.commands.commands.CreditAccountCommand;
import ma.enset.escqrs.commands.commands.DebitAccountCommand;
import ma.enset.escqrs.enums.OperationType;
import ma.enset.escqrs.query.dto.AccountOperationDTO;
import ma.enset.escqrs.query.dto.AccountOperationListDTO;
import ma.enset.escqrs.query.queries.WatchEventQuery;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.queryhandling.SubscriptionQueryResult;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import reactor.test.StepVerifier;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

/**
 * Tests de bout en bout via HTTP : commandes -> Event Store -> projection -> requêtes -> temps réel.
 * Profil "local" : H2 + Event Store JPA embarqué, donc aucun conteneur requis.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = "server.shutdown=immediate")
@ActiveProfiles("local")
@Timeout(90)
class EsCqrsFlowTest {

    @Value("${local.server.port}")
    int port;

    @Autowired CommandGateway commandGateway;
    @Autowired QueryGateway queryGateway;

    private final HttpClient http = HttpClient.newHttpClient();

    // ------------------------------------------------------------------ helpers HTTP

    private HttpResponse<String> send(String method, String path, String json) throws Exception {
        HttpRequest.Builder request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .timeout(Duration.ofSeconds(20))
                .header("Content-Type", "application/json");
        request.method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        return http.send(request.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
    }

    private String createAccount(double initialBalance) throws Exception {
        HttpResponse<String> response = send("POST", "/commands/accounts/add",
                "{\"initialBalance\": " + initialBalance + ", \"currency\": \"MAD\"}");
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).matches("[0-9a-f-]{36}");
        return response.body();
    }

    private HttpResponse<String> operation(String kind, String accountId, double amount) throws Exception {
        return send("POST", "/commands/accounts/" + kind,
                "{\"accountId\": \"" + accountId + "\", \"amount\": " + amount + ", \"currency\": \"MAD\"}");
    }

    private HttpResponse<String> updateStatus(String accountId, String status) throws Exception {
        return send("PUT", "/commands/accounts/updateStatus",
                "{\"accountId\": \"" + accountId + "\", \"status\": \"" + status + "\"}");
    }

    private String statement(String accountId) throws Exception {
        HttpResponse<String> response = send("GET", "/query/accounts/statement/" + accountId, null);
        assertThat(response.statusCode()).isEqualTo(200);
        return response.body();
    }

    // ------------------------------------------------------------------ tests

    @Test
    void commandsAreStoredAsEventsAndProjectedToTheReadModel() throws Exception {
        String id = createAccount(1000);
        assertThat(operation("credit", id, 500).statusCode()).isEqualTo(200);
        assertThat(operation("debit", id, 200).statusCode()).isEqualTo(200);

        // Event Store : l'historique complet et ordonné du compte
        String events = send("GET", "/commands/accounts/events/" + id, null).body();
        assertThat(JsonPath.<List<String>>read(events, "$[*].type")).containsExactly(
                "AccountCreatedEvent", "AccountActivatedEvent", "AccountCreditedEvent", "AccountDebitedEvent");
        assertThat(JsonPath.<List<Integer>>read(events, "$[*].sequenceNumber")).containsExactly(0, 1, 2, 3);
        assertThat(JsonPath.<Double>read(events, "$[2].payload.amount")).isEqualTo(500.0);

        // Modèle de lecture : mis à jour de façon asynchrone par la projection
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> {
            String statement = statement(id);
            assertThat(JsonPath.<Double>read(statement, "$.account.balance")).isEqualTo(1300.0);
            assertThat(JsonPath.<String>read(statement, "$.account.status")).isEqualTo("ACTIVATED");
            assertThat(JsonPath.<String>read(statement, "$.account.currency")).isEqualTo("MAD");
            assertThat(JsonPath.<List<String>>read(statement, "$.operations[*].type")).containsExactly("CREDIT", "DEBIT");
            assertThat(JsonPath.<List<Double>>read(statement, "$.operations[*].amount")).containsExactly(500.0, 200.0);
        });

        String all = send("GET", "/query/accounts/all", null).body();
        assertThat(JsonPath.<List<String>>read(all, "$[*].id")).contains(id);
    }

    @Test
    void overdraftIsRejectedAndProducesNoEvent() throws Exception {
        String id = createAccount(100);

        HttpResponse<String> response = operation("debit", id, 500);

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(response.body(), "$.error")).isEqualTo("Solde insuffisant : 100.0 MAD");
        String events = send("GET", "/commands/accounts/events/" + id, null).body();
        assertThat(JsonPath.<List<String>>read(events, "$[*].type"))
                .containsExactly("AccountCreatedEvent", "AccountActivatedEvent");
    }

    @Test
    void negativeInitialBalanceIsRejected() throws Exception {
        HttpResponse<String> response = send("POST", "/commands/accounts/add",
                "{\"initialBalance\": -50, \"currency\": \"MAD\"}");

        assertThat(response.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(response.body(), "$.error")).isEqualTo("Le solde initial ne peut pas être négatif");
    }

    @Test
    void suspendedAccountRefusesOperationsUntilReactivated() throws Exception {
        String id = createAccount(1000);
        assertThat(updateStatus(id, "SUSPENDED").statusCode()).isEqualTo(200);

        HttpResponse<String> refused = operation("credit", id, 50);
        assertThat(refused.statusCode()).isEqualTo(400);
        assertThat(JsonPath.<String>read(refused.body(), "$.error")).contains("n'est pas activé");
        assertThat(updateStatus(id, "SUSPENDED").statusCode()).isEqualTo(400); // statut inchangé

        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() ->
                assertThat(JsonPath.<String>read(statement(id), "$.account.status")).isEqualTo("SUSPENDED"));

        assertThat(updateStatus(id, "ACTIVATED").statusCode()).isEqualTo(200);
        assertThat(operation("credit", id, 50).statusCode()).isEqualTo(200);
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() ->
                assertThat(JsonPath.<Double>read(statement(id), "$.account.balance")).isEqualTo(1050.0));
    }

    @Test
    void unknownAccountIsReportedAsNotFound() throws Exception {
        assertThat(operation("credit", "inconnu", 10).statusCode()).isEqualTo(404);
        assertThat(send("GET", "/query/accounts/statement/inconnu", null).statusCode()).isEqualTo(404);
        assertThat(send("GET", "/commands/accounts/events/inconnu", null).body()).isEqualTo("[]");
    }

    @Test
    void subscriptionQueryPushesEachNewOperation() throws Exception {
        String id = createAccount(1000);
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> statement(id));

        SubscriptionQueryResult<AccountOperationListDTO, AccountOperationDTO> subscription = queryGateway.subscriptionQuery(
                new WatchEventQuery(id),
                ResponseTypes.instanceOf(AccountOperationListDTO.class),
                ResponseTypes.instanceOf(AccountOperationDTO.class));
        try {
            assertThat(subscription.initialResult().block(Duration.ofSeconds(10)).operations()).isEmpty();

            StepVerifier.create(subscription.updates())
                    .then(() -> commandGateway.sendAndWait(new CreditAccountCommand(id, 300, "MAD")))
                    .assertNext(operation -> {
                        assertThat(operation.accountId()).isEqualTo(id);
                        assertThat(operation.type()).isEqualTo(OperationType.CREDIT);
                        assertThat(operation.amount()).isEqualTo(300.0);
                    })
                    .then(() -> commandGateway.sendAndWait(new DebitAccountCommand(id, 120, "MAD")))
                    .assertNext(operation -> {
                        assertThat(operation.type()).isEqualTo(OperationType.DEBIT);
                        assertThat(operation.amount()).isEqualTo(120.0);
                    })
                    .thenCancel()
                    .verify(Duration.ofSeconds(20));
        } finally {
            subscription.close();
        }
    }

    @Test
    void watchEndpointStreamsOperationsAsServerSentEvents() throws Exception {
        String id = createAccount(1000);
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() -> statement(id));

        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/query/accounts/watch/" + id))
                .header("Accept", "text/event-stream").build();
        // Le flux doit s'ouvrir tout de suite, avant même la première opération
        HttpResponse<InputStream> stream = http.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
                .get(10, TimeUnit.SECONDS);
        assertThat(stream.statusCode()).isEqualTo(200);
        assertThat(stream.headers().firstValue("Content-Type").orElse("")).startsWith("text/event-stream");

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream.body(), StandardCharsets.UTF_8))) {
            CompletableFuture<String> firstMessage = CompletableFuture.supplyAsync(() -> {
                try {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        if (line.startsWith("data:")) return line.substring(5).trim();
                    }
                    return null;
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });

            assertThat(operation("credit", id, 77).statusCode()).isEqualTo(200);

            String data = firstMessage.get(20, TimeUnit.SECONDS);
            assertThat(JsonPath.<String>read(data, "$.type")).isEqualTo("CREDIT");
            assertThat(JsonPath.<Double>read(data, "$.amount")).isEqualTo(77.0);
            assertThat(JsonPath.<String>read(data, "$.accountId")).isEqualTo(id);
        }
    }

    @Test
    void watchEndpointReplaysExistingOperationsBeforeLiveOnes() throws Exception {
        String id = createAccount(1000);
        assertThat(operation("credit", id, 10).statusCode()).isEqualTo(200);
        assertThat(operation("debit", id, 4).statusCode()).isEqualTo(200);
        await().atMost(15, TimeUnit.SECONDS).untilAsserted(() ->
                assertThat(JsonPath.<Double>read(statement(id), "$.account.balance")).isEqualTo(1006.0));

        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/query/accounts/watch/" + id))
                .header("Accept", "text/event-stream").build();
        HttpResponse<InputStream> stream = http.sendAsync(request, HttpResponse.BodyHandlers.ofInputStream())
                .get(10, TimeUnit.SECONDS);

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream.body(), StandardCharsets.UTF_8))) {
            CompletableFuture<List<String>> firstThree = CompletableFuture.supplyAsync(() -> {
                try {
                    List<String> messages = new java.util.ArrayList<>();
                    String line;
                    while (messages.size() < 3 && (line = reader.readLine()) != null) {
                        if (line.startsWith("data:")) messages.add(line.substring(5).trim());
                    }
                    return messages;
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
            });

            assertThat(operation("credit", id, 500).statusCode()).isEqualTo(200);

            List<String> messages = firstThree.get(20, TimeUnit.SECONDS);
            assertThat(messages).hasSize(3);
            assertThat(messages.stream().map(m -> JsonPath.<Double>read(m, "$.amount"))).containsExactly(10.0, 4.0, 500.0);
            assertThat(messages.stream().map(m -> JsonPath.<String>read(m, "$.type"))).containsExactly("CREDIT", "DEBIT", "CREDIT");
        }
    }
}
