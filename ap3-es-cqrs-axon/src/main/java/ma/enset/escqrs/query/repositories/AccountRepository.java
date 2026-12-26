package ma.enset.escqrs.query.repositories;

import ma.enset.escqrs.query.entities.Account;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AccountRepository extends JpaRepository<Account, String> {
}
