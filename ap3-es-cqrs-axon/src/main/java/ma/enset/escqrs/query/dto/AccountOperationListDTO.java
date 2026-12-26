package ma.enset.escqrs.query.dto;

import java.util.List;

/** Enveloppe d'une liste d'opérations (même raison que {@link AccountListDTO}). */
public record AccountOperationListDTO(List<AccountOperationDTO> operations) {
}
