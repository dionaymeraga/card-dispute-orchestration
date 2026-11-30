package io.github.dionaymeraga.disputeworkers;

import io.camunda.client.annotation.JobWorker;
import io.camunda.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.Map;

@Component
public class ChargebackWorker {

    private static final Logger log = LoggerFactory.getLogger(ChargebackWorker.class);

    private final RestClient cardSystem;
    private final RestClient scheme;

    public ChargebackWorker(@Value("${card-system.url}") String cardSystemUrl,
                            @Value("${scheme.url}") String schemeUrl) {
        this.cardSystem = RestClient.create(cardSystemUrl);
        this.scheme = RestClient.create(schemeUrl);
    }

    @JobWorker(type = "initiate-chargeback")
    public Map<String, Object> initiateChargeback(
            @Variable(name = "transactionId") String transactionId,
            @Variable(name = "category") String category) {

        if (transactionId == null) {
            throw new IllegalStateException("Process variable 'transactionId' is missing");
        }

        Map<?, ?> transaction = cardSystem.get()
                .uri("/transactions/{id}", transactionId)
                .retrieve()
                .body(Map.class);

        // The PAN is only held here, for this one call. It never becomes a process variable.
        Map<?, ?> card = cardSystem.get()
                .uri("/cards/{cardId}/pan", transaction.get("cardId"))
                .retrieve()
                .body(Map.class);

        Map<String, Object> filing = new HashMap<>();
        filing.put("pan", card.get("pan"));
        filing.put("acquirerReference", transaction.get("acquirerReference"));
        filing.put("amount", transaction.get("amount"));
        filing.put("currency", transaction.get("currency"));
        filing.put("reasonCategory", category);

        try {
            Map<?, ?> chargeback = scheme.post()
                    .uri("/chargebacks")
                    .body(filing)
                    .retrieve()
                    .body(Map.class);

            log.info("Chargeback {} filed for {}", chargeback.get("caseId"), transactionId);
            return Map.of(
                    "chargebackCaseId", chargeback.get("caseId"),
                    "chargebackStatus", "FILED");

        } catch (HttpClientErrorException.Conflict alreadyFiled) {
            log.info("Chargeback for {} was already filed, treating it as done", transactionId);
            return Map.of("chargebackStatus", "ALREADY_FILED");
        }
    }
}