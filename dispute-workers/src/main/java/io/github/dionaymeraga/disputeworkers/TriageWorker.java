package io.github.dionaymeraga.disputeworkers;

import io.camunda.client.annotation.JobWorker;
import io.camunda.client.annotation.Variable;
import io.camunda.client.exception.CamundaError;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class TriageWorker {

    private static final Logger log = LoggerFactory.getLogger(TriageWorker.class);

    private final CardSystemClient cardSystem;
    private final TriageAgent agent;
    private final ObjectMapper json;

    public TriageWorker(CardSystemClient cardSystem, TriageAgent agent, ObjectMapper json) {
        this.cardSystem = cardSystem;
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

        // A missing transaction is a business problem, not a technical one: retrying won't help.
        Transaction transaction = cardSystem.findTransaction(transactionId)
                .orElseThrow(() -> CamundaError.bpmnError("TRANSACTION_NOT_FOUND",
                        "No transaction " + transactionId + " in the card system"));

        List<Transaction> cardTransactions = cardSystem.findTransactionsForCard(transaction.cardId());
        List<Dispute> previousDisputes = cardSystem.findDisputesForCard(transaction.cardId());
        String merchant = cardSystem.findMerchant(transaction.merchantId())
                .map(Merchant::toString)
                .orElse("unknown");

        String prompt = """
                You are triaging a card dispute.

                The cardholder says: "%s"

                The disputed transaction: %s

                The merchant: %s

                All recent transactions on this card: %s

                Earlier disputes on this card: %s

                If the card has many earlier disputes or the merchant has a high dispute rate,
                say so in the reasoning.

                Confidence means how clearly the data supports the category:
                HIGH: the data shows it directly, for example two identical charges at the
                same merchant a few minutes apart for a duplicate charge.
                MEDIUM: the data fits, but something important can't be checked from it.
                LOW: the data doesn't support it, or doesn't match the statement.

                Reply with only a JSON object, nothing else:
                {"transactionMatches": true or false,
                 "category": "DUPLICATE_CHARGE or FRAUD or ITEM_NOT_RECEIVED or WRONG_AMOUNT or OTHER",
                 "confidence": "HIGH or MEDIUM or LOW",
                 "reasoning": "at most two short sentences, under 60 words"}
                """.formatted(cardholderStatement, transaction, merchant, cardTransactions, previousDisputes);

        String answer = agent.ask(prompt);
        log.info("Triage answer for {}: {}", transactionId, answer);

        TriageResult triage = TriageResult.parse(answer, json);

        Map<String, Object> result = new HashMap<>();
        result.put("transactionMatches", triage.transactionMatches());
        result.put("category", triage.category());
        result.put("confidence", triage.confidence());
        result.put("agentReasoning", triage.reasoning());
        result.put("amount", transaction.amount());
        return result;
    }
}