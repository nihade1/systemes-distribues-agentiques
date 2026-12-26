package ma.enset.billing.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ma.enset.billing.repository.BillRepository;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.annotation.Profile;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

/**
 * Génère des factures de démonstration au démarrage. Les autres services pouvant ne pas être
 * encore enregistrés dans l'annuaire, on réessaie quelques fois sans bloquer le démarrage.
 */
@Component
@Profile("!test")
@RequiredArgsConstructor
@Slf4j
public class SampleBillsInitializer {

    private final BillingService billingService;
    private final BillRepository billRepository;

    @Async
    @EventListener(ApplicationReadyEvent.class)
    public void generate() throws InterruptedException {
        for (int attempt = 1; attempt <= 12; attempt++) {
            try {
                if (billRepository.count() > 0) return;
                int created = billingService.generateSampleBills();
                if (created > 0) {
                    log.info("{} factures de demonstration creees", created);
                    return;
                }
            } catch (Exception e) {
                log.warn("Services clients/produits pas encore disponibles (essai {}/12) : {}", attempt, e.getMessage());
            }
            Thread.sleep(10_000);
        }
        log.warn("Aucune facture generee : appeler POST /bills/generate une fois les services demarres");
    }
}
