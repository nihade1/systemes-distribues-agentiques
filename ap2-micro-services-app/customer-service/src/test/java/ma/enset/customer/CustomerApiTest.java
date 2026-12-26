package ma.enset.customer;

import ma.enset.customer.entities.Customer;
import ma.enset.customer.mcp.CustomerMcpTools;
import ma.enset.customer.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.contains;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Test autonome : ni service de configuration, ni annuaire, même si ceux-ci tournent sur la machine
@SpringBootTest(properties = {
        "spring.cloud.config.enabled=false",
        "spring.cloud.discovery.enabled=false",
        "eureka.client.enabled=false"})
@AutoConfigureMockMvc
@ActiveProfiles("test")
class CustomerApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired CustomerRepository customerRepository;
    @Autowired CustomerMcpTools tools;

    private Customer salma;

    @BeforeEach
    void setUp() {
        customerRepository.deleteAll();
        salma = customerRepository.save(Customer.builder().name("Salma Idrissi").email("salma@example.ma").build());
        customerRepository.save(Customer.builder().name("Youssef Alami").email("youssef@example.ma").build());
    }

    @Test
    void listsCustomersUnderApiWithTheirIdsExposed() throws Exception {
        mockMvc.perform(get("/api/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.customers[*].name", containsInAnyOrder("Salma Idrissi", "Youssef Alami")))
                .andExpect(jsonPath("$._embedded.customers[0].id").isNumber());
    }

    @Test
    void createsACustomer() throws Exception {
        mockMvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Imane Tazi\", \"email\": \"imane@example.ma\"}"))
                .andExpect(status().isCreated());

        assertThat(customerRepository.findByNameContainingIgnoreCase("imane")).hasSize(1);
    }

    @Test
    void emailProjectionOnlyShowsTheEmail() throws Exception {
        mockMvc.perform(get("/api/customers/{id}", salma.getId()).param("projection", "email"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("salma@example.ma"))
                .andExpect(jsonPath("$.name").doesNotExist());
    }

    @Test
    void searchesByNameIgnoringCase() throws Exception {
        mockMvc.perform(get("/api/customers/search/findByNameContainingIgnoreCase").param("name", "YOU"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.customers[*].name", contains("Youssef Alami")));
    }

    @Test
    void mcpToolsReadTheSameData() {
        assertThat(tools.listCustomers()).extracting(Customer::getName)
                .containsExactlyInAnyOrder("Salma Idrissi", "Youssef Alami");
        assertThat(tools.getCustomerById(salma.getId()).getEmail()).isEqualTo("salma@example.ma");
        assertThat(tools.getCustomerById(-1L)).isNull();
        assertThat(tools.searchCustomersByName("SAL")).extracting(Customer::getName).containsExactly("Salma Idrissi");
    }

    @Test
    void configEndpointsAnswerEvenWithoutTheConfigService() throws Exception {
        mockMvc.perform(get("/testConfig1")).andExpect(status().isOk()).andExpect(jsonPath("$.p1").value(0));
        mockMvc.perform(get("/testConfig2")).andExpect(status().isOk()).andExpect(jsonPath("$.x").value(0));
    }
}
