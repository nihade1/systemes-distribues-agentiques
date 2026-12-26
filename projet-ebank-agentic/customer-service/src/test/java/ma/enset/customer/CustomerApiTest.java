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
import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Test autonome : l'annuaire Eureka n'est pas requis
@SpringBootTest(properties = {"eureka.client.enabled=false", "spring.cloud.discovery.enabled=false"})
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
        salma = customerRepository.save(Customer.builder().firstName("Salma").lastName("Idrissi").email("salma@example.ma").build());
        customerRepository.save(Customer.builder().firstName("Youssef").lastName("Alami").email("youssef@example.ma").build());
    }

    @Test
    void listsAndReadsCustomers() throws Exception {
        mockMvc.perform(get("/customers"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].lastName", containsInAnyOrder("Idrissi", "Alami")));
        mockMvc.perform(get("/customers/{id}", salma.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("salma@example.ma"));
        mockMvc.perform(get("/customers/999999")).andExpect(status().isNotFound());
    }

    @Test
    void searchesByKeywordInNameOrEmailIgnoringCase() throws Exception {
        mockMvc.perform(get("/customers").param("keyword", "ALAM"))
                .andExpect(jsonPath("$[*].firstName", contains("Youssef")));
        mockMvc.perform(get("/customers").param("keyword", "salma@"))
                .andExpect(jsonPath("$[*].firstName", contains("Salma")));
        mockMvc.perform(get("/customers").param("keyword", "zzz")).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void createsUpdatesAndDeletesACustomer() throws Exception {
        mockMvc.perform(post("/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \" Imane \", \"lastName\": \"Tazi\", \"email\": \"imane@example.ma\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.firstName").value("Imane"));
        Long id = customerRepository.search("tazi").getFirst().getId();

        mockMvc.perform(put("/customers/{id}", id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"Imane\", \"lastName\": \"Tazi\", \"email\": \"i.tazi@example.ma\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("i.tazi@example.ma"));

        mockMvc.perform(delete("/customers/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/customers/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsIncompleteOrInvalidCustomers() throws Exception {
        mockMvc.perform(post("/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"X\", \"lastName\": \" \", \"email\": \"x@example.ma\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(post("/customers").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"firstName\": \"X\", \"lastName\": \"Y\", \"email\": \"pas-un-email\"}"))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/customers/999999"))
                .andExpect(jsonPath("$.error").value("Client introuvable : 999999"));
        assertThat(customerRepository.count()).isEqualTo(2);
    }

    @Test
    void mcpToolsReadTheSameData() {
        assertThat(tools.listCustomers()).hasSize(2);
        assertThat(tools.getCustomerById(salma.getId()).getLastName()).isEqualTo("Idrissi");
        assertThat(tools.getCustomerById(-1L)).isNull();
        assertThat(tools.searchCustomers("ALAMI")).extracting(Customer::getFirstName).containsExactly("Youssef");
    }
}
