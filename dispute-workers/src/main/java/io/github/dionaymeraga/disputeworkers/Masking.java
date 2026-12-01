package io.github.dionaymeraga.disputeworkers;

final class Masking {

    private Masking() {
    }

    /** Shows only the last four digits, e.g. ************0001. */
    static String pan(String pan) {
        if (pan == null || pan.length() < 4) {
            return "****";
        }
        return "*".repeat(pan.length() - 4) + pan.substring(pan.length() - 4);
    }
}