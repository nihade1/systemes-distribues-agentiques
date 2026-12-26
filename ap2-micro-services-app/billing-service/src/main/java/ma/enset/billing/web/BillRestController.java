package ma.enset.billing.web;

import lombok.RequiredArgsConstructor;
import ma.enset.billing.entities.Bill;
import ma.enset.billing.service.BillingService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class BillRestController {

    private final BillingService billingService;

    /** Facture complète : client et produits récupérés via OpenFeign. */
    @GetMapping("/bills/{id}")
    public ResponseEntity<Bill> getBill(@PathVariable Long id) {
        return billingService.getBill(id).map(ResponseEntity::ok).orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/bills")
    public List<Bill> getBills(@RequestParam(required = false) Long customerId) {
        return customerId == null ? billingService.getBills() : billingService.getBillsOfCustomer(customerId);
    }

    @PostMapping("/bills/generate")
    public Map<String, Integer> generate() {
        return Map.of("created", billingService.generateSampleBills());
    }
}
