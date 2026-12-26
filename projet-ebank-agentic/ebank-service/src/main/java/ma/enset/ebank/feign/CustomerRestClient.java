package ma.enset.ebank.feign;

import ma.enset.ebank.model.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.util.List;

/**
 * Client REST déclaratif vers customer-service (résolu par Eureka).
 * Chaque appel est protégé par un disjoncteur Resilience4J ; en cas d'échec,
 * {@link CustomerRestClientFallbackFactory} fournit une réponse de repli.
 */
@FeignClient(name = "customer-service", fallbackFactory = CustomerRestClientFallbackFactory.class)
public interface CustomerRestClient {

    @GetMapping("/customers/{id}")
    Customer getCustomerById(@PathVariable("id") Long id);

    @GetMapping("/customers")
    List<Customer> getAllCustomers();
}
