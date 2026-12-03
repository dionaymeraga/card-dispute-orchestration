package io.github.dionaymeraga.mockcardsystem;

import org.springframework.stereotype.Component;

import java.util.Map;
import java.util.Optional;

@Component
public class CardStore {

    private final Map<String, String> pansByCardId = Map.of(
            "card-01", "5100000000000001",
            "card-02", "5100000000000002",
            "card-03", "5100000000000003",
            "card-04", "5100000000000004",
            "card-05", "5100000000000005"
    );

    public Optional<CardPan> findPan(String cardId) {
        String pan = pansByCardId.get(cardId);
        return pan == null ? Optional.empty() : Optional.of(new CardPan(cardId, pan));
    }
}
