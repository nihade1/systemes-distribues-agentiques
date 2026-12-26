package ma.enset.escqrs.config;

import ma.enset.escqrs.exceptions.BusinessRuleException;
import ma.enset.escqrs.exceptions.CommandError;
import org.axonframework.commandhandling.CommandExecutionException;
import org.axonframework.commandhandling.CommandMessage;
import org.axonframework.messaging.InterceptorChain;
import org.axonframework.messaging.MessageHandlerInterceptor;
import org.axonframework.messaging.unitofwork.UnitOfWork;
import org.axonframework.modelling.command.AggregateNotFoundException;

/**
 * Enveloppe les erreurs du côté commande dans une CommandExecutionException porteuse d'un {@link CommandError}.
 * Avec Axon Server, l'appelant ne reçoit jamais l'exception d'origine (elle traverse le réseau) :
 * seuls le message et ces « details » lui parviennent.
 */
public class CommandErrorInterceptor implements MessageHandlerInterceptor<CommandMessage<?>> {

    @Override
    public Object handle(UnitOfWork<? extends CommandMessage<?>> unitOfWork, InterceptorChain interceptorChain) throws Exception {
        try {
            return interceptorChain.proceed();
        } catch (AggregateNotFoundException e) {
            throw new CommandExecutionException("Compte introuvable : " + e.getAggregateIdentifier(), e,
                    CommandError.ACCOUNT_NOT_FOUND);
        } catch (BusinessRuleException e) {
            throw new CommandExecutionException(e.getMessage(), e, CommandError.BUSINESS_RULE_VIOLATED);
        }
    }
}
