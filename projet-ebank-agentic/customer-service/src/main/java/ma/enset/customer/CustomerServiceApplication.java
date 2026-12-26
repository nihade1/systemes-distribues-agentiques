package ma.enset.customer;

import ma.enset.customer.entities.Customer;
import ma.enset.customer.repository.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;

import java.util.List;

@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    @Profile("!test")
    CommandLineRunner initCustomers(CustomerRepository customerRepository) {
        return args -> customerRepository.saveAll(List.of(
                Customer.builder().firstName("Salma").lastName("Idrissi").email("salma.idrissi@example.ma").build(),
                Customer.builder().firstName("Youssef").lastName("Alami").email("youssef.alami@example.ma").build(),
                Customer.builder().firstName("Imane").lastName("Tazi").email("imane.tazi@example.ma").build()));
    }
}
