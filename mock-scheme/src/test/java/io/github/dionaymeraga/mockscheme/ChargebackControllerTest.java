package io.github.dionaymeraga.mockscheme;

import org.junit.jupiter.api.Test;
import org.springframework.http.ResponseEntity;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ChargebackControllerTest {

    private final ChargebackController controller = new ChargebackController();

    @Test
    void filesANewChargeback() {
        ResponseEntity<Chargeback> response = controller.fileChargeback(request("REF-0001"));

        assertEquals(201, response.getStatusCode().value());
        assertEquals("REF-0001", response.getBody().acquirerReference());
        assertEquals("FILED", response.getBody().status());
    }

    @Test
    void rejectsTheSameReferenceTwice() {
        controller.fileChargeback(request("REF-0001"));

        ResponseEntity<Chargeback> second = controller.fileChargeback(request("REF-0001"));

        assertEquals(409, second.getStatusCode().value());
    }

    @Test
    void givesDifferentReferencesDifferentCaseIds() {
        String first = controller.fileChargeback(request("REF-0001")).getBody().caseId();
        String second = controller.fileChargeback(request("REF-0002")).getBody().caseId();

        assertNotEquals(first, second);
    }

    @Test
    void rejectsAFilingWithoutAPan() {
        ChargebackRequest noPan = new ChargebackRequest(
                null, "REF-0001", new BigDecimal("4.50"), "EUR", "DUPLICATE_CHARGE");

        assertEquals(400, controller.fileChargeback(noPan).getStatusCode().value());
    }

    private ChargebackRequest request(String acquirerReference) {
        return new ChargebackRequest(
                "5100000000000001", acquirerReference, new BigDecimal("4.50"), "EUR", "DUPLICATE_CHARGE");
    }
}