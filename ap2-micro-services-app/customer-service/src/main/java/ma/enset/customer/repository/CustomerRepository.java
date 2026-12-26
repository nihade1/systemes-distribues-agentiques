package ma.enset.customer.repository;

import ma.enset.customer.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;

@RepositoryRestResource
public interface CustomerRepository extends JpaRepository<Customer, Long> {
    // GET /api/customers/search/findByNameContainingIgnoreCase?name=sal
    List<Customer> findByNameContainingIgnoreCase(@Param("name") String name);
}
