package ma.enset.billing.model;

/** Client tel que renvoyé par customer-service (pas une entité JPA de ce service). */
public record Customer(Long id, String name, String email) {
}
