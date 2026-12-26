package ma.enset.billing.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.enset.billing.model.Customer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class Bill {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Instant billingDate;
    /** Seul l'identifiant du client est stocké : le client appartient à customer-service. */
    private Long customerId;
    @OneToMany(mappedBy = "bill")
    @Builder.Default
    private List<ProductItem> productItems = new ArrayList<>();
    /** Renseigné à la lecture, via OpenFeign. */
    @Transient
    private Customer customer;

    public double getTotal() {
        return productItems.stream().mapToDouble(ProductItem::getAmount).sum();
    }
}
