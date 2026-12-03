package io.github.dionaymeraga.mockcardsystem;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class CardController {

    private final CardStore store;

    public CardController(CardStore store) {
        this.store = store;
    }

    @GetMapping("/cards/{cardId}/pan")
    public ResponseEntity<CardPan> getPan(@PathVariable String cardId) {
        return store.findPan(cardId)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }
}