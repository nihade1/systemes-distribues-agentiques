package ma.enset.escqrs.exceptions;

/**
 * Levée par l'agrégat lorsqu'une commande viole une règle métier.
 */
public class BusinessRuleException extends RuntimeException {
    public BusinessRuleException(String message) {
        super(message);
    }
}
