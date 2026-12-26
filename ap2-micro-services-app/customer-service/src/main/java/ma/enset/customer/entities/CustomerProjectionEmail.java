package ma.enset.customer.entities;

import org.springframework.data.rest.core.config.Projection;

/** GET /api/customers?projection=email */
@Projection(name = "email", types = Customer.class)
public interface CustomerProjectionEmail {
    String getEmail();
}
