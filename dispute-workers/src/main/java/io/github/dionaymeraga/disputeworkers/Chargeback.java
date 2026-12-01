package io.github.dionaymeraga.disputeworkers;

import java.time.Instant;

public record Chargeback(
        String caseId,
        String acquirerReference,
        String status,
        Instant filedAt
) {}