package io.github.dionaymeraga.disputeworkers;

import tools.jackson.databind.ObjectMapper;

import java.util.Map;
import java.util.Set;

/**
 * What the triage agent said about a dispute, after checking it.
 * If the answer can't be read or has values the decision table doesn't know,
 * we fall back to a result that always goes to manual review.
 */
public record TriageResult(
        boolean transactionMatches,
        String category,
        String confidence,
        String reasoning
) {

    static final Set<String> CATEGORIES =
            Set.of("DUPLICATE_CHARGE", "FRAUD", "ITEM_NOT_RECEIVED", "WRONG_AMOUNT", "OTHER");
    static final Set<String> CONFIDENCE_LEVELS = Set.of("HIGH", "MEDIUM", "LOW");

    public static TriageResult parse(String answer, ObjectMapper json) {
        try {
            Map<?, ?> fields = json.readValue(stripFences(answer), Map.class);

            Object matches = fields.get("transactionMatches");
            Object category = fields.get("category");
            Object confidence = fields.get("confidence");
            Object reasoning = fields.get("reasoning");

            if (!(matches instanceof Boolean transactionMatches)) {
                return unusable("transactionMatches is missing or not true/false");
            }
            if (!CATEGORIES.contains(category)) {
                return unusable("unknown category " + category);
            }
            if (!CONFIDENCE_LEVELS.contains(confidence)) {
                return unusable("unknown confidence " + confidence);
            }

            return new TriageResult(transactionMatches, (String) category, (String) confidence,
                    reasoning == null ? "" : reasoning.toString());

        } catch (RuntimeException notJson) {
            return unusable("the answer was not valid JSON");
        }
    }

    /** A result that the decision table always sends to manual review. */
    static TriageResult unusable(String why) {
        return new TriageResult(false, "OTHER", "LOW", "Agent answer could not be used: " + why);
    }

    static String stripFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            int lastFence = trimmed.lastIndexOf("```");
            return trimmed.substring(firstNewline + 1, lastFence).trim();
        }
        return trimmed;
    }
}