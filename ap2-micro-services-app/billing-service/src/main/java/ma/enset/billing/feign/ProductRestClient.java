package ma.enset.billing.feign;

import ma.enset.billing.model.Product;
import ma.enset.billing.model.ProductPage;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

@FeignClient(name = "inventory-service")
public interface ProductRestClient {

    @GetMapping("/api/products/{id}")
    Product getProductById(@PathVariable("id") String id);

    @GetMapping("/api/products")
    ProductPage getAllProducts();
}
