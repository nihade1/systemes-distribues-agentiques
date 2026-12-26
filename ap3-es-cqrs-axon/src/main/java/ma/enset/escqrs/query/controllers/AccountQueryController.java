package ma.enset.escqrs.query.controllers;

import lombok.RequiredArgsConstructor;
import ma.enset.escqrs.query.dto.AccountDTO;
import ma.enset.escqrs.query.dto.AccountListDTO;
import ma.enset.escqrs.query.dto.AccountOperationDTO;
import ma.enset.escqrs.query.dto.AccountOperationListDTO;
import ma.enset.escqrs.query.dto.AccountStatementResponseDTO;
import ma.enset.escqrs.query.queries.GetAccountStatementQuery;
import ma.enset.escqrs.query.queries.GetAllAccountsQuery;
import ma.enset.escqrs.query.queries.WatchEventQuery;
import org.axonframework.messaging.responsetypes.ResponseTypes;
import org.axonframework.queryhandling.QueryGateway;
import org.axonframework.queryhandling.SubscriptionQueryResult;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.List;
import java.util.concurrent.CompletableFuture;

/**
 * Côté lecture (Query Side) : les requêtes de consultation passent par le QueryGateway.
 */
@RestController
@RequestMapping("/query/accounts")
@RequiredArgsConstructor
public class AccountQueryController {

    private final QueryGateway queryGateway;

    @GetMapping("/all")
    public CompletableFuture<List<AccountDTO>> allAccounts() {
        return queryGateway.query(new GetAllAccountsQuery(), ResponseTypes.instanceOf(AccountListDTO.class))
                .thenApply(AccountListDTO::accounts);
    }

    @GetMapping("/statement/{accountId}")
    public CompletableFuture<ResponseEntity<AccountStatementResponseDTO>> statement(@PathVariable String accountId) {
        return queryGateway.query(new GetAccountStatementQuery(accountId),
                        ResponseTypes.optionalInstanceOf(AccountStatementResponseDTO.class))
                .thenApply(statement -> statement.map(ResponseEntity::ok)
                        .orElseGet(() -> ResponseEntity.notFound().build()));
    }

    /**
     * Suivi temps réel (Server-Sent Events) : envoie d'abord les opérations existantes,
     * puis chaque nouvelle opération dès qu'elle est projetée.
     * Un commentaire SSE initial ouvre le flux immédiatement, même si le compte n'a encore aucune opération.
     */
    @GetMapping(value = "/watch/{accountId}", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<AccountOperationDTO>> watch(@PathVariable String accountId) {
        SubscriptionQueryResult<AccountOperationListDTO, AccountOperationDTO> result = queryGateway.subscriptionQuery(
                new WatchEventQuery(accountId),
                ResponseTypes.instanceOf(AccountOperationListDTO.class),
                ResponseTypes.instanceOf(AccountOperationDTO.class));
        Flux<ServerSentEvent<AccountOperationDTO>> operations = result.initialResult()
                .flatMapMany(initial -> Flux.fromIterable(initial.operations()))
                .concatWith(result.updates())
                .map(operation -> ServerSentEvent.builder(operation).build());
        return Flux.just(ServerSentEvent.<AccountOperationDTO>builder().comment("flux ouvert").build())
                .concatWith(operations)
                .doFinally(signal -> result.close());
    }
}
