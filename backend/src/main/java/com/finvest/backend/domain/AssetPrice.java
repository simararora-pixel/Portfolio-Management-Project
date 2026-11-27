package com.finvest.backend.domain;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "asset_prices")
@IdClass(DatedValueId.class)
public class AssetPrice {
    @Id
    @Column(name = "asset_id")
    private Integer ownerId;

    @Id
    @Column(name = "price_date")
    private LocalDate date;

    @Column(name = "close_price", nullable = false, precision = 15, scale = 2)
    private BigDecimal close;

    @Column(name = "source", length = 60)
    private String source;

    public AssetPrice() {
    }

    public AssetPrice(Integer assetId, LocalDate date, BigDecimal close, String source) {
        this.ownerId = assetId;
        this.date = date;
        this.close = close;
        this.source = source;
    }

    public Integer getAssetId() { return ownerId; }
    public LocalDate getDate() { return date; }
    public BigDecimal getClose() { return close; }
    public void setClose(BigDecimal close) { this.close = close; }
    public String getSource() { return source; }
    public void setSource(String source) { this.source = source; }
}
