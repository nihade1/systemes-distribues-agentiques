package ma.enset.customer.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Paramètres customer.params.* fournis par le service de configuration.
 * Classe modifiable (et non record) : Spring Cloud ne peut re-lier les valeurs
 * lors d'un /actuator/refresh que sur un bean doté de setters.
 */
@ConfigurationProperties(prefix = "customer.params")
@Getter @Setter
public class CustomerConfigParams {
    private int x;
    private int y;
}
