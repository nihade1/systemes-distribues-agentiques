package ma.enset.ebank.exceptions;

public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(String accountId) {
        super("Compte introuvable : " + accountId);
    }
}
