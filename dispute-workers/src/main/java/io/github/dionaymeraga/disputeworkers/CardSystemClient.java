package io.github.dionaymeraga.disputeworkers;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/** Everything the workers need from the bank's card system, in one place. */
@Component
public class CardSystemClient {

    private final RestClient http;

    public CardSystemClient(@Value("${card-system.url}") String url) {
        this.http = RestClient.create(url);
    }

    public Optional<Transaction> findTransaction(String id) {
        try {
            return Optional.ofNullable(http.get()
                    .uri("/transactions/{id}", id)
                    .retrieve()
                    .body(Transaction.class));
        } catch (HttpClientErrorException.NotFound notFound) {
            return Optional.empty();
        }
    }

    public List<Transaction> findTransactionsForCard(String cardId) {
        return http.get()
                .uri("/cards/{cardId}/transactions", cardId)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Transaction>>() {});
    }

    public List<Dispute> findDisputesForCard(String cardId) {
        return http.get()
                .uri("/cards/{cardId}/disputes", cardId)
                .retrieve()
                .body(new ParameterizedTypeReference<List<Dispute>>() {});
    }

    public Optional<Merchant> findMerchant(String id) {
        try {
            return Optional.ofNullable(http.get()
                    .uri("/merchants/{id}", id)
                    .retrieve()
                    .body(Merchant.class));
        } catch (HttpClientErrorException.NotFound notFound) {
            return Optional.empty();
        }
    }

    public CardPan findPan(String cardId) {
        return http.get()
                .uri("/cards/{cardId}/pan", cardId)
                .retrieve()
                .body(CardPan.class);
    }
}