package com.finvest.backend.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "benchmarks")
public class Benchmark {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "benchmark_id")
    private Integer id;

    @Column(name = "name", nullable = false, length = 100)
    private String name;

    @Column(name = "ticker", nullable = false, length = 30, unique = true)
    private String ticker;

    public Integer getId() { return id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getTicker() { return ticker; }
    public void setTicker(String ticker) { this.ticker = ticker; }
}
