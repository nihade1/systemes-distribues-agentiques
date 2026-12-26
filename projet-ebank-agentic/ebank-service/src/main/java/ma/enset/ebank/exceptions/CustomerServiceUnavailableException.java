package ma.enset.ebank.exceptions;

/** L'opération exige une réponse fiable de customer-service, qui est indisponible. */
public class CustomerServiceUnavailableException extends RuntimeException {
    public CustomerServiceUnavailableException() {
        super("Le service clients est momentanément indisponible, réessayez dans quelques instants");
    }
}
