package ma.enset.ebank.web;

import ma.enset.ebank.exceptions.AccountNotFoundException;
import ma.enset.ebank.exceptions.BusinessRuleException;
import ma.enset.ebank.exceptions.CustomerServiceUnavailableException;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {

    @ExceptionHandler(AccountNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public Map<String, String> notFound(AccountNotFoundException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(BusinessRuleException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public Map<String, String> businessRule(BusinessRuleException e) {
        return Map.of("error", e.getMessage());
    }

    @ExceptionHandler(CustomerServiceUnavailableException.class)
    @ResponseStatus(HttpStatus.SERVICE_UNAVAILABLE)
    public Map<String, String> unavailable(CustomerServiceUnavailableException e) {
        return Map.of("error", e.getMessage());
    }
}
