package com.finvest.backend.repository;

import com.finvest.backend.domain.Benchmark;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface BenchmarkRepository extends JpaRepository<Benchmark, Integer> {
    Optional<Benchmark> findByTickerIgnoreCase(String ticker);
}
