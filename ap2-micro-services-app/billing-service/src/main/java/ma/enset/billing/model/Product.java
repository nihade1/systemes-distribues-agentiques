package ma.enset.billing.model;

/** Produit tel que renvoyé par inventory-service. */
public record Product(String id, String name, double price, int quantity) {
}
