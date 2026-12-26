package ma.enset.billing.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/** Réponse HAL de GET /api/products : { "_embedded": { "products": [...] } } */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ProductPage(@JsonProperty("_embedded") Embedded embedded) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Embedded(List<Product> products) {
    }

    public List<Product> content() {
        return embedded == null || embedded.products() == null ? List.of() : embedded.products();
    }
}
