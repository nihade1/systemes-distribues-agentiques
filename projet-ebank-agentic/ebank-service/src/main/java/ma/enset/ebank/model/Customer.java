package ma.enset.ebank.model;

/** Client tel que renvoyé par customer-service (pas une entité JPA de ce service). */
public record Customer(Long id, String firstName, String lastName, String email) {

    private static final String UNAVAILABLE = "indisponible";

    /** Client de repli, retourné quand customer-service ne répond pas. */
    public static Customer unavailable(Long id) {
        return new Customer(id, "Client", UNAVAILABLE, UNAVAILABLE);
    }

    public boolean isUnavailable() {
        return UNAVAILABLE.equals(email);
    }
}
