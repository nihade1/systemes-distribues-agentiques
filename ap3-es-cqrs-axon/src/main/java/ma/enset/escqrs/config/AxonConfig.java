package ma.enset.escqrs.config;

import org.axonframework.commandhandling.CommandBus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AxonConfig {

    @Autowired
    public void registerCommandErrorInterceptor(CommandBus commandBus) {
        commandBus.registerHandlerInterceptor(new CommandErrorInterceptor());
    }
}
