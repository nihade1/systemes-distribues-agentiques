package ma.enset.billing.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Réponse HAL de GET /api/customers : { "_embedded": { "customers": [...] } } */
@JsonIgnoreProperties(ignoreUnknown = true)
public record CustomerPage(@JsonProperty("_embedded") Embedded embedded) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Embedded(List<Customer> customers) {
    }

    public List<Customer> content() {
        return embedded == null || embedded.customers() == null ? List.of() : embedded.customers();
    }
}
