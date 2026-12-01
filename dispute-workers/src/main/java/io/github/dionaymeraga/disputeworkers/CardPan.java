package io.github.dionaymeraga.disputeworkers;

/** Holds a full card number. toString() masks it, so it can't leak into a log by accident. */
public record CardPan(String cardId, String pan) {

    @Override
    public String toString() {
        return "CardPan[cardId=" + cardId + ", pan=" + Masking.pan(pan) + "]";
    }
}