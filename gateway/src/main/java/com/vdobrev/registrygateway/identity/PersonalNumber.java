package com.vdobrev.registrygateway.identity;

import java.util.Objects;

public record PersonalNumber(String value) {

    private static final int VISIBLE_DIGITS = 4;

    public PersonalNumber {
        Objects.requireNonNull(value, "value");
        if (value.length() <= VISIBLE_DIGITS) {
            throw new IllegalArgumentException("Personal number is too short");
        }
    }

    public String masked() {
        var hidden = value.length() - VISIBLE_DIGITS;
        return "*".repeat(hidden) + value.substring(hidden);
    }

    @Override
    public String toString() {
        return masked();
    }
}
