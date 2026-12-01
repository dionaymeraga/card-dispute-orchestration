package io.github.dionaymeraga.disputeworkers;

import java.math.BigDecimal;

public record ChargebackRequest(
        String pan,
        String acquirerReference,
        BigDecimal amount,
        String currency,
        String reasonCategory
) {

    @Override
    public String toString() {
        return "ChargebackRequest[pan=" + Masking.pan(pan) + ", acquirerReference=" + acquirerReference
                + ", amount=" + amount + ", currency=" + currency + ", reasonCategory=" + reasonCategory + "]";
    }
}