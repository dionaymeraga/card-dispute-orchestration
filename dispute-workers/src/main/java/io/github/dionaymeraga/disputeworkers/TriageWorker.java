package io.github.dionaymeraga.disputeworkers;

import io.camunda.client.annotation.JobWorker;
import io.camunda.client.annotation.Variable;
import io.camunda.client.exception.CamundaError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class TriageWorker {

    private static final Logger log = LoggerFactory.getLogger(TriageWorker.class);

    private final RestClient cardSystem;
    private final TriageAgent agent;
    private final ObjectMapper json;

    public TriageWorker(@Value("${card-system.url}") String cardSystemUrl,
                        TriageAgent agent,
                        ObjectMapper json) {
        this.cardSystem = RestClient.create(cardSystemUrl);
        this.agent = agent;
        this.json = json;
    }

    @JobWorker(type = "triage-dispute")
    public Map<String, Object> triage(
            @Variable(name = "transactionId") String transactionId,
            @Variable(name = "cardholderStatement") String cardholderStatement) {

        if (transactionId == null) {
            throw new IllegalStateException("Process variable 'transactionId' is missing");
        }

        Map<?, ?> transaction;
        try {
            transaction = cardSystem.get()
                    .uri("/transactions/{id}", transactionId)
                    .retrieve()
                    .body(Map.class);
        } catch (HttpClientErrorException.NotFound notFound) {
            // A business problem, not a technical one: retrying won't help.
            throw CamundaError.bpmnError("TRANSACTION_NOT_FOUND",
                    "No transaction " + transactionId + " in the card system");
        }

        Object cardId = transaction.get("cardId");

        List<?> cardTransactions = cardSystem.get()
                .uri("/cards/{cardId}/transactions", cardId)
                .retrieve()
                .body(List.class);

        List<?> previousDisputes = cardSystem.get()
                .uri("/cards/{cardId}/disputes", cardId)
                .retrieve()
                .body(List.class);

        Map<?, ?> merchant = findMerchant(transaction.get("merchantId"));

        String prompt = """
                You are triaging a card dispute.

                The cardholder says: "%s"

                The disputed transaction: %s

                The merchant: %s

                All recent transactions on this card: %s

                Earlier disputes on this card: %s

                If the card has many earlier disputes or the merchant has a high dispute rate,
                say so in the reasoning.

                Reply with only a JSON object, nothing else:
                {"transactionMatches": true or false,
                 "category": "DUPLICATE_CHARGE or FRAUD or ITEM_NOT_RECEIVED or WRONG_AMOUNT or OTHER",
                 "confidence": "HIGH or MEDIUM or LOW",
                 "reasoning": "one or two sentences"}
                """.formatted(cardholderStatement, transaction, merchant, cardTransactions, previousDisputes);

        String answer = agent.ask(prompt);
        log.info("Triage answer for {}: {}", transactionId, answer);

        TriageResult triage = TriageResult.parse(answer, json);

        Map<String, Object> result = new HashMap<>();
        result.put("transactionMatches", triage.transactionMatches());
        result.put("category", triage.category());
        result.put("confidence", triage.confidence());
        result.put("agentReasoning", triage.reasoning());
        result.put("amount", transaction.get("amount"));
        return result;
    }

    /** The merchant is extra context, so if it's missing we carry on without it. */
    private Map<?, ?> findMerchant(Object merchantId) {
        try {
            return cardSystem.get()
                    .uri("/merchants/{id}", merchantId)
                    .retrieve()
                    .body(Map.class);
        } catch (HttpClientErrorException.NotFound notFound) {
            return Map.of();
        }
    }
}