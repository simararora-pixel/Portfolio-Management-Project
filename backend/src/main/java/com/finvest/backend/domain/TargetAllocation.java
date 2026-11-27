package com.finvest.backend.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "target_allocations")
@IdClass(TargetAllocationId.class)
public class TargetAllocation {
    @Id
    @Column(name = "portfolio_id")
    private Integer portfolioId;

    @Id
    @Column(name = "asset_id")
    private Integer assetId;

    @Column(name = "target_weight_pct", nullable = false, precision = 6, scale = 2)
    private BigDecimal targetWeightPct;

    @Column(name = "updated_by")
    private Integer updatedBy;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    public TargetAllocation() {
    }

    public TargetAllocation(Integer portfolioId, Integer assetId, BigDecimal targetWeightPct, Integer updatedBy) {
        this.portfolioId = portfolioId;
        this.assetId = assetId;
        this.targetWeightPct = targetWeightPct;
        this.updatedBy = updatedBy;
    }

    public Integer getPortfolioId() { return portfolioId; }
    public Integer getAssetId() { return assetId; }
    public BigDecimal getTargetWeightPct() { return targetWeightPct; }
}
