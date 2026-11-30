package io.github.dionaymeraga.mockscheme;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

@RestController
public class ChargebackController {

    private static final Logger log = LoggerFactory.getLogger(ChargebackController.class);

    // Requests can arrive at the same time.
    private final Map<String, Chargeback> casesByReference = new ConcurrentHashMap<>();
    private final AtomicInteger nextCaseNumber = new AtomicInteger(1);

    @PostMapping("/chargebacks")
    public ResponseEntity<Chargeback> fileChargeback(@RequestBody ChargebackRequest request) {

        if (request.pan() == null || request.acquirerReference() == null) {
            return ResponseEntity.badRequest().build();
        }

        Chargeback chargeback = new Chargeback(
                "CB-" + nextCaseNumber.getAndIncrement(),
                request.acquirerReference(), "FILED", Instant.now());

        // putIfAbsent checks and stores in one step, so two requests for the same reference can't both get through.
        Chargeback existing = casesByReference.putIfAbsent(request.acquirerReference(), chargeback);
        if (existing != null) {
            return ResponseEntity.status(409).build();
        }

        log.info("Chargeback {} filed for {}, PAN ending {}", chargeback.caseId(),
                request.acquirerReference(),
                request.pan().substring(request.pan().length() - 4));

        return ResponseEntity.status(201).body(chargeback);
    }
}