package ma.enset.inventory;

import ma.enset.inventory.entities.Product;
import ma.enset.inventory.mcp.InventoryMcpTools;
import ma.enset.inventory.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Test autonome : ni service de configuration, ni annuaire, même si ceux-ci tournent sur la machine
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InventoryApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired ProductRepository productRepository;
    @Autowired InventoryMcpTools tools;

    @BeforeEach
    void setUp() {
        productRepository.deleteAll();
        productRepository.saveAll(List.of(
                Product.builder().id("P-1").name("Clavier").price(250).quantity(5).build(),
                Product.builder().id("P-2").name("Souris").price(120).quantity(0).build()));
    }

    @Test
    void listsProductsUnderApiWithTheirIdsExposed() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.products[*].id", containsInAnyOrder("P-1", "P-2")));
    }

    @Test
    void readsOneProductAndReports404ForUnknownOnes() throws Exception {
        mockMvc.perform(get("/api/products/P-1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Clavier"))
                .andExpect(jsonPath("$.price").value(250.0));
        mockMvc.perform(get("/api/products/inconnu")).andExpect(status().isNotFound());
    }

    @Test
    void inStockToolLeavesOutProductsWithNoQuantity() {
        assertThat(tools.listProducts()).hasSize(2);
        assertThat(tools.listProductsInStock()).extracting(Product::getId).containsExactly("P-1");
        assertThat(tools.getProductById("P-2").getQuantity()).isZero();
        assertThat(tools.getProductById("inconnu")).isNull();
    }
}
