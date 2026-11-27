package com.finvest.backend.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * portfolios.user_id is the OWNER of the portfolio (the client).
 * total_value is a cached figure: the API always recomputes market value
 * from holdings x current prices + cash, and refreshes this cache whenever
 * the app changes the portfolio.
 */
@Entity
@Table(name = "portfolios")
public class Portfolio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "portfolio_id")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id")
    private User owner;

    @Column(name = "portfolio_name", nullable = false, length = 100)
    private String name;

    @Column(name = "total_value", precision = 15, scale = 2)
    private BigDecimal totalValue = BigDecimal.ZERO;

    @Column(name = "available_cash", precision = 15, scale = 2)
    private BigDecimal availableCash = BigDecimal.ZERO;

    @Column(name = "created_at", insertable = false, updatable = false)
    private LocalDateTime createdAt;

    public Integer getId() { return id; }
    public User getOwner() { return owner; }
    public void setOwner(User owner) { this.owner = owner; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public BigDecimal getTotalValue() { return totalValue == null ? BigDecimal.ZERO : totalValue; }
    public void setTotalValue(BigDecimal totalValue) { this.totalValue = totalValue; }
    public BigDecimal getAvailableCash() { return availableCash == null ? BigDecimal.ZERO : availableCash; }
    public void setAvailableCash(BigDecimal availableCash) { this.availableCash = availableCash; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
