package io.github.dionaymeraga.disputeworkers;

import org.junit.jupiter.api.Test;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TriageResultTest {

    private final ObjectMapper json = JsonMapper.builder().build();

    @Test
    void readsAValidAnswer() {
        String answer = """
                {"transactionMatches": true, "category": "DUPLICATE_CHARGE",
                 "confidence": "HIGH", "reasoning": "Two identical charges two minutes apart."}
                """;

        TriageResult result = TriageResult.parse(answer, json);

        assertTrue(result.transactionMatches());
        assertEquals("DUPLICATE_CHARGE", result.category());
        assertEquals("HIGH", result.confidence());
        assertEquals("Two identical charges two minutes apart.", result.reasoning());
    }

    @Test
    void readsAnAnswerWrappedInACodeBlock() {
        String answer = """
                ```json
                {"transactionMatches": false, "category": "FRAUD", "confidence": "MEDIUM", "reasoning": "x"}
                ```
                """;

        TriageResult result = TriageResult.parse(answer, json);

        assertEquals("FRAUD", result.category());
        assertEquals("MEDIUM", result.confidence());
    }

    @Test
    void sendsTextThatIsNotJsonToManualReview() {
        TriageResult result = TriageResult.parse("Sorry, I can't help with that.", json);

        assertSentToManualReview(result);
    }

    @Test
    void sendsAnUnknownCategoryToManualReview() {
        String answer = """
                {"transactionMatches": true, "category": "SUBSCRIPTION", "confidence": "HIGH", "reasoning": "x"}
                """;

        assertSentToManualReview(TriageResult.parse(answer, json));
    }

    @Test
    void sendsAnUnknownConfidenceToManualReview() {
        String answer = """
                {"transactionMatches": true, "category": "DUPLICATE_CHARGE", "confidence": "VERY HIGH", "reasoning": "x"}
                """;

        assertSentToManualReview(TriageResult.parse(answer, json));
    }

    @Test
    void sendsAMissingTransactionMatchesToManualReview() {
        String answer = """
                {"category": "DUPLICATE_CHARGE", "confidence": "HIGH", "reasoning": "x"}
                """;

        assertSentToManualReview(TriageResult.parse(answer, json));
    }

    /** transactionMatches = false always hits the first rule of the decision table: manual review. */
    private void assertSentToManualReview(TriageResult result) {
        assertFalse(result.transactionMatches());
        assertEquals("OTHER", result.category());
        assertEquals("LOW", result.confidence());
        assertTrue(result.reasoning().startsWith("Agent answer could not be used"));
    }
}
