package ma.enset.billing;

import ma.enset.billing.entities.Bill;
import ma.enset.billing.feign.CustomerRestClient;
import ma.enset.billing.feign.ProductRestClient;
import ma.enset.billing.mcp.BillingMcpTools;
import ma.enset.billing.model.Customer;
import ma.enset.billing.model.CustomerPage;
import ma.enset.billing.model.Product;
import ma.enset.billing.model.ProductPage;
import ma.enset.billing.repository.BillRepository;
import ma.enset.billing.repository.ProductItemRepository;
import ma.enset.billing.service.BillingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Les deux clients OpenFeign sont remplacés par des doublures : le service de facturation
 * est testé seul, sans customer-service ni inventory-service.
 */
// Test autonome : ni service de configuration, ni annuaire, même si ceux-ci tournent sur la machine
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BillingServiceTest {

    @MockitoBean CustomerRestClient customerRestClient;
    @MockitoBean ProductRestClient productRestClient;

    @Autowired BillingService billingService;
    @Autowired BillRepository billRepository;
    @Autowired ProductItemRepository productItemRepository;
    @Autowired BillingMcpTools tools;
    @Autowired MockMvc mockMvc;

    private static final Customer SALMA = new Customer(1L, "Salma Idrissi", "salma@example.ma");
    private static final Customer YOUSSEF = new Customer(2L, "Youssef Alami", "youssef@example.ma");
    private static final Product LAPTOP = new Product("P-1", "Ordinateur", 9000, 4);
    private static final Product PRINTER = new Product("P-2", "Imprimante", 2000, 2);
    private static final Product SCREEN = new Product("P-3", "Ecran", 1500, 0); // en rupture

    @BeforeEach
    void setUp() {
        productItemRepository.deleteAll();
        billRepository.deleteAll();
        when(customerRestClient.getAllCustomers())
                .thenReturn(new CustomerPage(new CustomerPage.Embedded(List.of(SALMA, YOUSSEF))));
        when(productRestClient.getAllProducts())
                .thenReturn(new ProductPage(new ProductPage.Embedded(List.of(LAPTOP, PRINTER, SCREEN))));
        when(customerRestClient.getCustomerById(1L)).thenReturn(SALMA);
        when(customerRestClient.getCustomerById(2L)).thenReturn(YOUSSEF);
        when(productRestClient.getProductById("P-1")).thenReturn(LAPTOP);
        when(productRestClient.getProductById("P-2")).thenReturn(PRINTER);
    }

    @Test
    void generatesOneBillPerCustomerWithInStockProductsOnly() {
        assertThat(billingService.generateSampleBills()).isEqualTo(2);

        List<Bill> bills = billingService.getBills();
        assertThat(bills).hasSize(2);
        assertThat(bills).allSatisfy(bill ->
                assertThat(bill.getProductItems()).extracting(item -> item.getProductId()).containsExactly("P-1", "P-2"));
    }

    @Test
    void billIsEnrichedWithCustomerAndProductsAndItsTotalIsComputed() {
        billingService.generateSampleBills();

        Bill second = billingService.getBillsOfCustomer(2L).getFirst();

        assertThat(second.getCustomer()).isEqualTo(YOUSSEF);
        assertThat(second.getProductItems()).extracting(item -> item.getProduct().name())
                .containsExactly("Ordinateur", "Imprimante");
        // 2e client : quantité 2 pour chaque produit -> 2 x 9000 + 2 x 2000
        assertThat(second.getTotal()).isEqualTo(22_000.0);
    }

    @Test
    void emptyHalPageIsTreatedAsAnEmptyList() {
        when(customerRestClient.getAllCustomers()).thenReturn(new CustomerPage(null));

        assertThat(billingService.generateSampleBills()).isZero();
        assertThat(billRepository.count()).isZero();
    }

    @Test
    void restApiReturnsFullBillsAnd404ForUnknownOnes() throws Exception {
        billingService.generateSampleBills();
        Long id = billingService.getBillsOfCustomer(1L).getFirst().getId();

        mockMvc.perform(get("/bills/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.customer.name").value("Salma Idrissi"))
                .andExpect(jsonPath("$.productItems[*].product.name", contains("Ordinateur", "Imprimante")))
                .andExpect(jsonPath("$.total").value(11_000.0));
        mockMvc.perform(get("/bills").param("customerId", "2")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(1)));
        mockMvc.perform(get("/bills")).andExpect(status().isOk()).andExpect(jsonPath("$", hasSize(2)));
        mockMvc.perform(get("/bills/999999")).andExpect(status().isNotFound());
    }

    @Test
    void mcpToolsExposeTheSameBills() {
        billingService.generateSampleBills();

        assertThat(tools.listBills()).hasSize(2);
        assertThat(tools.listBillsOfCustomer(1L)).hasSize(1);
        assertThat(tools.getBillById(999_999L)).isNull();
    }
}
