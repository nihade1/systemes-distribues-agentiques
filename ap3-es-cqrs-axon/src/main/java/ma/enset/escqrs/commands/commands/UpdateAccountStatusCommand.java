package ma.enset.escqrs.commands.commands;

import ma.enset.escqrs.enums.AccountStatus;
import org.axonframework.modelling.command.TargetAggregateIdentifier;

public record UpdateAccountStatusCommand(@TargetAggregateIdentifier String id, AccountStatus status) {
}
