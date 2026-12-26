package ma.enset.billing.service;

import lombok.RequiredArgsConstructor;
import ma.enset.billing.entities.Bill;
import ma.enset.billing.entities.ProductItem;
import ma.enset.billing.feign.CustomerRestClient;
import ma.enset.billing.feign.ProductRestClient;
import ma.enset.billing.model.Customer;
import ma.enset.billing.model.Product;
import ma.enset.billing.repository.BillRepository;
import ma.enset.billing.repository.ProductItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

/**
 * Une facture ne stocke que des identifiants (client, produits) ;
 * les détails sont récupérés auprès des autres micro-services via OpenFeign.
 */
@Service
@Transactional
@RequiredArgsConstructor
public class BillingService {

    private final BillRepository billRepository;
    private final ProductItemRepository productItemRepository;
    private final CustomerRestClient customerRestClient;
    private final ProductRestClient productRestClient;

    @Transactional(readOnly = true)
    public Optional<Bill> getBill(Long id) {
        return billRepository.findById(id).map(this::enrich);
    }

    @Transactional(readOnly = true)
    public List<Bill> getBills() {
        return billRepository.findAll().stream().map(this::enrich).toList();
    }

    @Transactional(readOnly = true)
    public List<Bill> getBillsOfCustomer(Long customerId) {
        return billRepository.findByCustomerId(customerId).stream().map(this::enrich).toList();
    }

    /** Crée une facture par client, contenant chaque produit en stock. Retourne le nombre de factures créées. */
    public int generateSampleBills() {
        List<Customer> customers = customerRestClient.getAllCustomers().content();
        List<Product> products = productRestClient.getAllProducts().content();
        int quantity = 1;
        for (Customer customer : customers) {
            Bill bill = billRepository.save(Bill.builder().billingDate(Instant.now()).customerId(customer.id()).build());
            for (Product product : products) {
                if (product.quantity() <= 0) continue;
                bill.getProductItems().add(productItemRepository.save(ProductItem.builder()
                        .bill(bill)
                        .productId(product.id())
                        .unitPrice(product.price())
                        .quantity(quantity)
                        .build()));
            }
            quantity++;
        }
        return customers.size();
    }

    private Bill enrich(Bill bill) {
        bill.setCustomer(customerRestClient.getCustomerById(bill.getCustomerId()));
        bill.getProductItems().forEach(item -> item.setProduct(productRestClient.getProductById(item.getProductId())));
        return bill;
    }
}
