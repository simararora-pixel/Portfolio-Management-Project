package com.finvest.backend.domain;

import java.util.Arrays;

/** The three portal roles. dbValue is exactly what is stored in users.role. */
public enum Role {
    ADMIN("Administrator"),
    MANAGER("Portfolio Manager"),
    CLIENT("Client");

    private final String dbValue;

    Role(String dbValue) {
        this.dbValue = dbValue;
    }

    public String dbValue() {
        return dbValue;
    }

    public static Role fromDb(String value) {
        return Arrays.stream(values())
                .filter(r -> r.dbValue.equalsIgnoreCase(value) || r.name().equalsIgnoreCase(value))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Unknown role: " + value));
    }
}
