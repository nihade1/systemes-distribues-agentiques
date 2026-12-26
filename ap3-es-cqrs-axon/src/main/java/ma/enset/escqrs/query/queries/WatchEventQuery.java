package ma.enset.escqrs.query.queries;

/** Requête d'abonnement : suivre en temps réel les opérations d'un compte. */
public record WatchEventQuery(String accountId) {
}
