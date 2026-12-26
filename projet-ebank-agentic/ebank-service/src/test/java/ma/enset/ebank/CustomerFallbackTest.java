package ma.enset.ebank;

import feign.FeignException;
import feign.Request;
import feign.RequestTemplate;
import ma.enset.ebank.feign.CustomerRestClient;
import ma.enset.ebank.feign.CustomerRestClientFallbackFactory;
import ma.enset.ebank.model.Customer;
import org.junit.jupiter.api.Test;

import java.net.ConnectException;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeoutException;

import static org.assertj.core.api.Assertions.assertThat;

/** Réponses de repli : une panne donne un client « indisponible », un 404 donne « pas de client ». */
class CustomerFallbackTest {

    private final CustomerRestClientFallbackFactory factory = new CustomerRestClientFallbackFactory();

    private static FeignException notFound() {
        Request request = Request.create(Request.HttpMethod.GET, "/customers/7", Map.of(), null, new RequestTemplate());
        return new FeignException.NotFound("404", request, null, Map.of());
    }

    @Test
    void outageGivesAPlaceholderCustomerAndAnEmptyList() {
        for (Throwable cause : new Throwable[]{new ConnectException("refused"), new TimeoutException(), new RuntimeException("circuit ouvert")}) {
            CustomerRestClient fallback = factory.create(cause);

            Customer customer = fallback.getCustomerById(7L);
            assertThat(customer.id()).isEqualTo(7L);
            assertThat(customer.isUnavailable()).isTrue();
            assertThat(fallback.getAllCustomers()).isEmpty();
        }
    }

    @Test
    void notFoundMeansTheCustomerDoesNotExist() {
        assertThat(factory.create(notFound()).getCustomerById(7L)).isNull();
    }

    @Test
    void notFoundIsRecognisedEvenWhenWrappedByTheCircuitBreaker() {
        assertThat(factory.create(new ExecutionException(notFound())).getCustomerById(7L)).isNull();
    }

    @Test
    void realCustomersAreNeverMistakenForTheFallback() {
        assertThat(new Customer(1L, "Salma", "Idrissi", "salma@example.ma").isUnavailable()).isFalse();
    }
}
