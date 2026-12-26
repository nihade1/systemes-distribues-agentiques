package ma.enset.ebank.exceptions;

/** Règle métier violée (solde insuffisant, montant invalide, devises différentes…). */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
