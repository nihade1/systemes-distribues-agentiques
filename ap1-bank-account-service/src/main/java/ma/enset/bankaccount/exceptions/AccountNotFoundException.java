package ma.enset.bankaccount.exceptions;

public class AccountNotFoundException extends RuntimeException {
    public AccountNotFoundException(String id) {
        super("Compte introuvable : " + id);
    }
}
