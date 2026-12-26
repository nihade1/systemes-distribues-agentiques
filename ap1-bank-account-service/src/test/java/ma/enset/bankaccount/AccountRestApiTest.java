package ma.enset.bankaccount;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.enset.bankaccount.dto.BankAccountRequestDTO;
import ma.enset.bankaccount.enums.AccountType;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests de l'API REST (/api), de Spring Data REST et de la documentation OpenAPI. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AccountRestApiTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;

    private String createAccount(double balance, AccountType type) throws Exception {
        String body = objectMapper.writeValueAsString(new BankAccountRequestDTO(balance, "MAD", type));
        String response = mockMvc.perform(post("/api/bankAccounts").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id", notNullValue()))
                .andExpect(jsonPath("$.createdAt", notNullValue()))
                .andExpect(jsonPath("$.balance").value(balance))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(response).get("id").asText();
    }

    @Test
    void createsReadsUpdatesAndDeletesAnAccount() throws Exception {
        String id = createAccount(7000, AccountType.CURRENT_ACCOUNT);

        mockMvc.perform(get("/api/bankAccounts/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.type").value("CURRENT_ACCOUNT"))
                .andExpect(jsonPath("$.currency").value("MAD"));

        mockMvc.perform(get("/api/bankAccounts"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].id", hasItem(id)));

        // Mise à jour partielle : seul le solde change, le reste est conservé
        mockMvc.perform(put("/api/bankAccounts/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"balance\": 9500}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.balance").value(9500.0))
                .andExpect(jsonPath("$.type").value("CURRENT_ACCOUNT"))
                .andExpect(jsonPath("$.currency").value("MAD"));

        mockMvc.perform(delete("/api/bankAccounts/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/bankAccounts/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void returns404ForUnknownAccount() throws Exception {
        mockMvc.perform(get("/api/bankAccounts/inconnu"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Compte introuvable : inconnu"));
        mockMvc.perform(delete("/api/bankAccounts/inconnu")).andExpect(status().isNotFound());
    }

    @Test
    void springDataRestExposesAccountsWithProjectionAndSearch() throws Exception {
        String id = createAccount(1234, AccountType.SAVING_ACCOUNT);

        // La projection p1 n'expose que id, type et balance
        mockMvc.perform(get("/bankAccounts/{id}", id).param("projection", "p1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.balance").value(1234.0))
                .andExpect(jsonPath("$.type").value("SAVING_ACCOUNT"))
                .andExpect(jsonPath("$.currency").doesNotExist());

        mockMvc.perform(get("/bankAccounts/search/byType").param("t", "SAVING_ACCOUNT"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$._embedded.bankAccounts[*].balance", hasItem(1234.0)));
    }

    @Test
    void openApiDocumentationDescribesTheRestApi() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/bankAccounts']").exists())
                .andExpect(jsonPath("$.paths['/api/bankAccounts/{id}']").exists());
    }
}
