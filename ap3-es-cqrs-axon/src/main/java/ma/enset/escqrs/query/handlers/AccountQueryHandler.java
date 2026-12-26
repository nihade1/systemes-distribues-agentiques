package ma.enset.escqrs.query.handlers;

import lombok.RequiredArgsConstructor;
import ma.enset.escqrs.query.dto.AccountDTO;
import ma.enset.escqrs.query.dto.AccountListDTO;
import ma.enset.escqrs.query.dto.AccountOperationDTO;
import ma.enset.escqrs.query.dto.AccountOperationListDTO;
import ma.enset.escqrs.query.dto.AccountStatementResponseDTO;
import ma.enset.escqrs.query.queries.GetAccountStatementQuery;
import ma.enset.escqrs.query.queries.GetAllAccountsQuery;
import ma.enset.escqrs.query.queries.WatchEventQuery;
import ma.enset.escqrs.query.repositories.AccountOperationRepository;
import ma.enset.escqrs.query.repositories.AccountRepository;
import org.axonframework.queryhandling.QueryHandler;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

/**
 * Côté lecture : répond aux requêtes à partir des données projetées, sous forme de DTOs.
 */
@Component
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class AccountQueryHandler {

    private final AccountRepository accountRepository;
    private final AccountOperationRepository operationRepository;

    @QueryHandler
    public AccountListDTO on(GetAllAccountsQuery query) {
        return new AccountListDTO(accountRepository.findAll().stream().map(AccountDTO::from).toList());
    }

    @QueryHandler
    public Optional<AccountStatementResponseDTO> on(GetAccountStatementQuery query) {
        return accountRepository.findById(query.accountId())
                .map(account -> new AccountStatementResponseDTO(AccountDTO.from(account), operationsOf(query.accountId())));
    }

    /** Résultat initial de la requête d'abonnement : les opérations déjà enregistrées. */
    @QueryHandler
    public AccountOperationListDTO on(WatchEventQuery query) {
        return new AccountOperationListDTO(operationsOf(query.accountId()));
    }

    private List<AccountOperationDTO> operationsOf(String accountId) {
        return operationRepository.findByAccountIdOrderByIdAsc(accountId).stream()
                .map(AccountOperationDTO::from)
                .toList();
    }
}
