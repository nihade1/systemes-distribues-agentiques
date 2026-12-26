package ma.enset.customer.repository;

import ma.enset.customer.entities.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    @Query("""
            select c from Customer c
            where lower(c.firstName) like lower(concat('%', :keyword, '%'))
               or lower(c.lastName) like lower(concat('%', :keyword, '%'))
               or lower(c.email) like lower(concat('%', :keyword, '%'))
            order by c.id""")
    List<Customer> search(@Param("keyword") String keyword);
}
