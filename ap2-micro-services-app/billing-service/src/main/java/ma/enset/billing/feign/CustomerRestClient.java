package ma.enset.billing.feign;

import ma.enset.billing.model.Customer;
import ma.enset.billing.model.CustomerPage;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Client REST déclaratif : « customer-service » est résolu via l'annuaire Eureka. */
@FeignClient(name = "customer-service")
public interface CustomerRestClient {

    @GetMapping("/api/customers/{id}")
    Customer getCustomerById(@PathVariable("id") Long id);

    @GetMapping("/api/customers")
    CustomerPage getAllCustomers();
}
