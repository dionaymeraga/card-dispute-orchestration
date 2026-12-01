package io.github.dionaymeraga.disputeworkers;

import io.camunda.client.annotation.JobWorker;
import io.camunda.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
public class ChargebackWorker {

    private static final Logger log = LoggerFactory.getLogger(ChargebackWorker.class);

    private final CardSystemClient cardSystem;
    private final SchemeClient scheme;

    public ChargebackWorker(CardSystemClient cardSystem, SchemeClient scheme) {
        this.cardSystem = cardSystem;
        this.scheme = scheme;
    }

    @JobWorker(type = "initiate-chargeback")
    public Map<String, Object> initiateChargeback(
            @Variable(name = "transactionId") String transactionId,
            @Variable(name = "category") String category) {

        if (transactionId == null) {
            throw new IllegalStateException("Process variable 'transactionId' is missing");
        }

        Transaction transaction = cardSystem.findTransaction(transactionId)
                .orElseThrow(() -> new IllegalStateException(
                        "Transaction " + transactionId + " disappeared after triage"));

        // The PAN is only held here, for this one call. It never becomes a process variable.
        CardPan card = cardSystem.findPan(transaction.cardId());

        ChargebackRequest filing = new ChargebackRequest(
                card.pan(),
                transaction.acquirerReference(),
                transaction.amount(),
                transaction.currency(),
                category);

        Optional<Chargeback> filed = scheme.fileIfNotAlreadyFiled(filing);

        if (filed.isEmpty()) {
            log.info("Chargeback for {} was already filed, treating it as done", transactionId);
            return Map.of("chargebackStatus", "ALREADY_FILED");
        }

        log.info("Chargeback {} filed for {}", filed.get().caseId(), transactionId);
        return Map.of(
                "chargebackCaseId", filed.get().caseId(),
                "chargebackStatus", "FILED");
    }
}