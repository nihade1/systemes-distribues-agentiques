package ma.enset.escqrs.query.dto;

import java.util.List;

/**
 * Enveloppe d'une liste de comptes.
 * Les messages Axon étant sérialisés en JSON, une List « nue » perdrait le type de ses éléments
 * en traversant Axon Server ; un DTO enveloppe conserve ce typage.
 */
public record AccountListDTO(List<AccountDTO> accounts) {
}
