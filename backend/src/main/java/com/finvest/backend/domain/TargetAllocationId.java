package com.finvest.backend.domain;

import java.io.Serializable;
import java.util.Objects;

public class TargetAllocationId implements Serializable {
    private Integer portfolioId;
    private Integer assetId;

    public TargetAllocationId() {
    }

    public TargetAllocationId(Integer portfolioId, Integer assetId) {
        this.portfolioId = portfolioId;
        this.assetId = assetId;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof TargetAllocationId other)) return false;
        return Objects.equals(portfolioId, other.portfolioId) && Objects.equals(assetId, other.assetId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(portfolioId, assetId);
    }
}
