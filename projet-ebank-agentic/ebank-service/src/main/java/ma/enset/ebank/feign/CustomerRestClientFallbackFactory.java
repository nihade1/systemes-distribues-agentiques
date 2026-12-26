package ma.enset.ebank.feign;

import feign.FeignException;
import lombok.extern.slf4j.Slf4j;
import ma.enset.ebank.model.Customer;
import org.springframework.cloud.openfeign.FallbackFactory;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Réponses de repli lorsque customer-service est en panne, trop lent, ou que le disjoncteur est ouvert.
 * Le service bancaire reste ainsi utilisable : seul le détail du client est dégradé.
 */
@Component
@Slf4j
public class CustomerRestClientFallbackFactory implements FallbackFactory<CustomerRestClient> {

    @Override
    public CustomerRestClient create(Throwable cause) {
        boolean notFound = isNotFound(cause);
        if (!notFound) {
            log.warn("customer-service indisponible, reponse de repli : {}", cause.toString());
        }
        return new CustomerRestClient() {
            @Override
            public Customer getCustomerById(Long id) {
                // 404 : le client n'existe réellement pas — ce n'est pas une panne
                return notFound ? null : Customer.unavailable(id);
            }

            @Override
            public List<Customer> getAllCustomers() {
                return List.of();
            }
        };
    }

    static boolean isNotFound(Throwable cause) {
        for (Throwable t = cause; t != null; t = t.getCause()) {
            if (t instanceof FeignException.NotFound) return true;
            if (t.getCause() == t) break;
        }
        return false;
    }
}
