package io.github.dionaymeraga.disputeworkers;

public record Merchant(
        String id,
        String name,
        String category,
        double disputeRatePercent
) {}