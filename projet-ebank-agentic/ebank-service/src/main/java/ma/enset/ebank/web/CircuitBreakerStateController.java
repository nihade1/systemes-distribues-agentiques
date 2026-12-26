package ma.enset.ebank.web;

import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.circuitbreaker.CircuitBreakerRegistry;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * Observation des disjoncteurs : état (CLOSED, OPEN, HALF_OPEN) et statistiques.
 * Pratique pour constater l'ouverture du circuit quand customer-service est arrêté.
 */
@RestController
public class CircuitBreakerStateController {

    private final CircuitBreakerRegistry registry;

    public CircuitBreakerStateController(CircuitBreakerRegistry registry) {
        this.registry = registry;
    }

    public record CircuitBreakerState(String name, String state, float failureRate,
                                      int successfulCalls, int failedCalls, long notPermittedCalls) {
    }

    @GetMapping("/circuit-breakers")
    public List<CircuitBreakerState> circuitBreakers() {
        return registry.getAllCircuitBreakers().stream()
                .map(CircuitBreakerStateController::describe)
                .toList();
    }

    private static CircuitBreakerState describe(CircuitBreaker breaker) {
        CircuitBreaker.Metrics metrics = breaker.getMetrics();
        return new CircuitBreakerState(breaker.getName(), breaker.getState().name(), metrics.getFailureRate(),
                metrics.getNumberOfSuccessfulCalls(), metrics.getNumberOfFailedCalls(), metrics.getNumberOfNotPermittedCalls());
    }
}
