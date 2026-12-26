package ma.enset.escqrs.exceptions;

/**
 * Code d'erreur joint aux échecs de commande (« details » de CommandExecutionException).
 * Contrairement à la classe de l'exception d'origine, il survit au transport via Axon Server.
 */
public enum CommandError {
    ACCOUNT_NOT_FOUND, BUSINESS_RULE_VIOLATED
}
