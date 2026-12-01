package io.github.dionaymeraga.disputeworkers;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.Optional;

/** Files chargebacks with the card scheme (Mastercard or Visa). */
@Component
public class SchemeClient {

    private final RestClient http;

    public SchemeClient(@Value("${scheme.url}") String url) {
        this.http = RestClient.create(url);
    }

    /** Files the chargeback. Returns empty if the scheme says it was already filed (409),
     * so a retry after a timeout doesn't count as a failure.
     */
    public Optional<Chargeback> fileIfNotAlreadyFiled(ChargebackRequest request) {
        try {
            return Optional.ofNullable(http.post()
                    .uri("/chargebacks")
                    .body(request)
                    .retrieve()
                    .body(Chargeback.class));
        } catch (HttpClientErrorException.Conflict alreadyFiled) {
            return Optional.empty();
        }
    }
}