package ma.enset.inventory.repository;

import ma.enset.inventory.entities.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.data.rest.core.annotation.RepositoryRestResource;

import java.util.List;

@RepositoryRestResource
public interface ProductRepository extends JpaRepository<Product, String> {
    // GET /api/products/search/findByQuantityGreaterThan?quantity=0
    List<Product> findByQuantityGreaterThan(@Param("quantity") int quantity);
}
