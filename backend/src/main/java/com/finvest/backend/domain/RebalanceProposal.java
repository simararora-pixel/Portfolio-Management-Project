package com.finvest.backend.domain;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "rebalance_proposals")
public class RebalanceProposal {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "proposal_id")
    private Integer id;

    @Column(name = "portfolio_id", nullable = false)
    private Integer portfolioId;

    @Column(name = "created_by")
    private Integer createdBy;

    @Column(name = "status", nullable = false, length = 10)
    private String status = "PROPOSED";

    /** One trade per line: "BUY|assetId|TICKER|qty" or "SELL|...". */
    @Column(name = "trades_summary", nullable = false)
    private String tradesSummary;

    @Column(name = "before_allocation", nullable = false)
    private String beforeAllocation;

    @Column(name = "after_allocation")
    private String afterAllocation;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "executed_at")
    private LocalDateTime executedAt;

    public Integer getId() { return id; }
    public Integer getPortfolioId() { return portfolioId; }
    public void setPortfolioId(Integer portfolioId) { this.portfolioId = portfolioId; }
    public Integer getCreatedBy() { return createdBy; }
    public void setCreatedBy(Integer createdBy) { this.createdBy = createdBy; }
    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }
    public String getTradesSummary() { return tradesSummary; }
    public void setTradesSummary(String tradesSummary) { this.tradesSummary = tradesSummary; }
    public String getBeforeAllocation() { return beforeAllocation; }
    public void setBeforeAllocation(String beforeAllocation) { this.beforeAllocation = beforeAllocation; }
    public String getAfterAllocation() { return afterAllocation; }
    public void setAfterAllocation(String afterAllocation) { this.afterAllocation = afterAllocation; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getExecutedAt() { return executedAt; }
    public void setExecutedAt(LocalDateTime executedAt) { this.executedAt = executedAt; }
}
