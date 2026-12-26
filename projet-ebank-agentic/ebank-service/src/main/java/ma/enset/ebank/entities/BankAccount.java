package ma.enset.ebank.entities;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Transient;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import ma.enset.ebank.enums.AccountType;
import ma.enset.ebank.model.Customer;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @Builder
public class BankAccount {
    @Id
    private String id;
    private double balance;
    private Instant createdAt;
    private String currency;
    @Enumerated(EnumType.STRING)
    private AccountType type;
    /** Seul l'identifiant du client est stocké : le client appartient à customer-service. */
    private Long customerId;
    /** Renseigné à la lecture, via OpenFeign. */
    @Transient
    private Customer customer;
    @OneToMany(mappedBy = "account")
    @JsonIgnore
    @Builder.Default
    private List<AccountOperation> operations = new ArrayList<>();
}
