package io.github.dionaymeraga.mockcardsystem;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TransactionStoreTest {

    private final TransactionStore store = new TransactionStore();

    @Test
    void findsAKnownTransaction() {
        Optional<Transaction> found = store.findById("tx-1002");

        assertTrue(found.isPresent());
        assertEquals("card-01", found.get().cardId());
    }

    @Test
    void returnsEmptyForAnUnknownTransaction() {
        assertTrue(store.findById("tx-9999").isEmpty());
    }

    @Test
    void findsAllTransactionsForACard() {
        List<Transaction> card01 = store.findByCardId("card-01");

        assertEquals(2, card01.size());
        assertTrue(card01.stream().allMatch(t -> t.cardId().equals("card-01")));
    }
}