package com.finvest.backend.domain;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.Objects;

/** Composite key (owner id + date) shared by asset_prices and benchmark_prices. */
public class DatedValueId implements Serializable {
    private Integer ownerId;
    private LocalDate date;

    public DatedValueId() {
    }

    public DatedValueId(Integer ownerId, LocalDate date) {
        this.ownerId = ownerId;
        this.date = date;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof DatedValueId other)) return false;
        return Objects.equals(ownerId, other.ownerId) && Objects.equals(date, other.date);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ownerId, date);
    }
}
