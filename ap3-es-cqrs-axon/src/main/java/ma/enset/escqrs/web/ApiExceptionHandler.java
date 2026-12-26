package ma.enset.escqrs.web;

import ma.enset.escqrs.exceptions.CommandError;
import org.axonframework.commandhandling.CommandExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

/**
 * Traduit les échecs de commande en réponses HTTP : 404 si le compte n'existe pas,
 * 400 si une règle métier est violée.
 */
@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(CommandExecutionException.class)
    public ResponseEntity<Map<String, String>> commandFailed(CommandExecutionException e) {
        boolean notFound = e.getDetails()
                .map(details -> CommandError.ACCOUNT_NOT_FOUND.name().equals(String.valueOf(details)))
                .orElse(false);
        return ResponseEntity
                .status(notFound ? HttpStatus.NOT_FOUND : HttpStatus.BAD_REQUEST)
                .body(Map.of("error", String.valueOf(e.getMessage())));
    }
}
