package com.aresa.domain;

public final class CanonicalUserPair {
    private CanonicalUserPair() { }

    public static String low(String first, String second) {
        return first.compareTo(second) <= 0 ? first : second;
    }

    public static String high(String first, String second) {
        return first.compareTo(second) <= 0 ? second : first;
    }
}