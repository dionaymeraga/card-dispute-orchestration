package io.github.dionaymeraga.disputeworkers;

import io.camunda.client.annotation.JobWorker;
import io.camunda.client.annotation.Variable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.Map;

@Component
public class NotifyBankWorker {

    private static final Logger log = LoggerFactory.getLogger(NotifyBankWorker.class);

    @JobWorker(type = "notify-bank")
    public Map<String, Object> notifyBank(
            @Variable(name = "transactionId") String transactionId,
            @Variable(name = "analystNote") String analystNote) {

        log.info("Notifying bank: no chargeback for {}. Reason: {}", transactionId, analystNote);

        return Map.of("bankNotified", true);
    }
}