package ma.enset.inventory;

import ma.enset.inventory.entities.Product;
import ma.enset.inventory.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

import java.util.List;

@SpringBootApplication
public class InventoryServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InventoryServiceApplication.class, args);
    }

    @Bean
    @Profile("!test")
    CommandLineRunner initProducts(ProductRepository productRepository) {
        return args -> productRepository.saveAll(List.of(
                Product.builder().id("P-001").name("Ordinateur portable").price(9500).quantity(12).build(),
                Product.builder().id("P-002").name("Imprimante laser").price(2300).quantity(7).build(),
                Product.builder().id("P-003").name("Smartphone").price(4200).quantity(30).build(),
                Product.builder().id("P-004").name("Ecran 27 pouces").price(1900).quantity(0).build()));
    }
}
