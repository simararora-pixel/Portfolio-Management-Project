package com.finvest.backend.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "benchmark_prices")
@IdClass(DatedValueId.class)
public class BenchmarkPrice {
    @Id
    @Column(name = "benchmark_id")
    private Integer ownerId;

    @Id
    @Column(name = "price_date")
    private LocalDate date;

    @Column(name = "close_value", nullable = false, precision = 15, scale = 2)
    private BigDecimal close;

    @Column(name = "source", length = 60)
    private String source;

    public BenchmarkPrice() {
    }

    public BenchmarkPrice(Integer benchmarkId, LocalDate date, BigDecimal close, String source) {
        this.ownerId = benchmarkId;
        this.date = date;
        this.close = close;
        this.source = source;
    }

    public Integer getBenchmarkId() { return ownerId; }
    public LocalDate getDate() { return date; }
    public BigDecimal getClose() { return close; }
    public void setClose(BigDecimal close) { this.close = close; }
    public void setSource(String source) { this.source = source; }
}
