package ma.enset.customer.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Vérifie la configuration centralisée. Après modification du dépôt de configuration,
 * POST /actuator/refresh recharge les valeurs sans redémarrer le service (@RefreshScope).
 */
@RestController
@RefreshScope
public class ConfigTestRestController {

    @Value("${global.params.p1:0}")
    private int p1;
    @Value("${global.params.p2:0}")
    private int p2;

    private final CustomerConfigParams customerConfigParams;

    public ConfigTestRestController(CustomerConfigParams customerConfigParams) {
        this.customerConfigParams = customerConfigParams;
    }

    @GetMapping("/testConfig1")
    public Map<String, Integer> globalParams() {
        return Map.of("p1", p1, "p2", p2);
    }

    @GetMapping("/testConfig2")
    public CustomerConfigParams customerParams() {
        return customerConfigParams;
    }
}
