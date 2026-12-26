package ma.enset.customer.web;

import lombok.RequiredArgsConstructor;
import ma.enset.customer.entities.Customer;
import ma.enset.customer.repository.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequiredArgsConstructor
public class CustomerRestController {

    private final CustomerRepository customerRepository;

    public record CustomerRequest(String firstName, String lastName, String email) {
    }

    @GetMapping("/customers")
    public List<Customer> customers(@RequestParam(required = false) String keyword) {
        return keyword == null || keyword.isBlank() ? customerRepository.findAll() : customerRepository.search(keyword.trim());
    }

    @GetMapping("/customers/{id}")
    public Customer customer(@PathVariable Long id) {
        return find(id);
    }

    @PostMapping("/customers")
    @ResponseStatus(HttpStatus.CREATED)
    public Customer create(@RequestBody CustomerRequest request) {
        validate(request);
        return customerRepository.save(Customer.builder()
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .email(request.email().trim())
                .build());
    }

    @PutMapping("/customers/{id}")
    public Customer update(@PathVariable Long id, @RequestBody CustomerRequest request) {
        validate(request);
        Customer customer = find(id);
        customer.setFirstName(request.firstName().trim());
        customer.setLastName(request.lastName().trim());
        customer.setEmail(request.email().trim());
        return customerRepository.save(customer);
    }

    @DeleteMapping("/customers/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        customerRepository.delete(find(id));
    }

    private Customer find(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable : " + id));
    }

    private static void validate(CustomerRequest request) {
        if (isBlank(request.firstName()) || isBlank(request.lastName()) || isBlank(request.email())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le prénom, le nom et l'e-mail sont obligatoires");
        }
        if (!request.email().contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "L'e-mail n'est pas valide");
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
