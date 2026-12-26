package ma.enset.escqrs.query.dto;

import java.util.List;

/** Relevé d'un compte : état courant + historique des opérations. */
public record AccountStatementResponseDTO(AccountDTO account, List<AccountOperationDTO> operations) {
}
