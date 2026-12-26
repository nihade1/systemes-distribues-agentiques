package ma.enset.escqrs.commands.dto;

import java.time.Instant;

/**
 * Vue simplifiée d'un événement lu dans l'Event Store.
 */
public record StoredEventDTO(long sequenceNumber, Instant timestamp, String type, Object payload) {
}
