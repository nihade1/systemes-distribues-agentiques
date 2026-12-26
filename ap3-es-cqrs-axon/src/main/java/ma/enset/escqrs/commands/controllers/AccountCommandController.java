package ma.enset.escqrs.commands.controllers;

import lombok.RequiredArgsConstructor;
import ma.enset.escqrs.commands.commands.AddAccountCommand;
import ma.enset.escqrs.commands.commands.CreditAccountCommand;
import ma.enset.escqrs.commands.commands.DebitAccountCommand;
import ma.enset.escqrs.commands.commands.UpdateAccountStatusCommand;
import ma.enset.escqrs.commands.dto.AddNewAccountRequestDTO;
import ma.enset.escqrs.commands.dto.CreditAccountRequestDTO;
import ma.enset.escqrs.commands.dto.DebitAccountRequestDTO;
import ma.enset.escqrs.commands.dto.StoredEventDTO;
import ma.enset.escqrs.commands.dto.UpdateAccountStatusRequestDTO;
import org.axonframework.commandhandling.gateway.CommandGateway;
import org.axonframework.eventsourcing.eventstore.EventStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Côté écriture (Command Side) : chaque requête REST est transformée en commande
 * puis expédiée sur le bus de commandes via le CommandGateway.
 */
@RestController
@RequestMapping("/commands/accounts")
@RequiredArgsConstructor
public class AccountCommandController {

    private final CommandGateway commandGateway;
    private final EventStore eventStore;

    /** Crée un compte et retourne son identifiant. */
    @PostMapping("/add")
    public CompletableFuture<String> addNewAccount(@RequestBody AddNewAccountRequestDTO request) {
        return commandGateway.send(new AddAccountCommand(
                UUID.randomUUID().toString(), request.initialBalance(), request.currency()));
    }

    @PostMapping("/credit")
    public CompletableFuture<String> creditAccount(@RequestBody CreditAccountRequestDTO request) {
        return commandGateway.send(new CreditAccountCommand(request.accountId(), request.amount(), request.currency()))
                .thenApply(result -> request.accountId());
    }

    @PostMapping("/debit")
    public CompletableFuture<String> debitAccount(@RequestBody DebitAccountRequestDTO request) {
        return commandGateway.send(new DebitAccountCommand(request.accountId(), request.amount(), request.currency()))
                .thenApply(result -> request.accountId());
    }

    @PutMapping("/updateStatus")
    public CompletableFuture<String> updateStatus(@RequestBody UpdateAccountStatusRequestDTO request) {
        return commandGateway.send(new UpdateAccountStatusCommand(request.accountId(), request.status()))
                .thenApply(result -> request.accountId());
    }

    /** Historique complet d'un compte, lu directement dans l'Event Store. */
    @GetMapping("/events/{accountId}")
    public List<StoredEventDTO> events(@PathVariable String accountId) {
        return eventStore.readEvents(accountId).asStream()
                .map(event -> new StoredEventDTO(
                        event.getSequenceNumber(),
                        event.getTimestamp(),
                        event.getPayloadType().getSimpleName(),
                        event.getPayload()))
                .toList();
    }
}
