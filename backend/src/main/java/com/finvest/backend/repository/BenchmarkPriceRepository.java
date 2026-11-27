package com.finvest.backend.repository;

import com.finvest.backend.domain.BenchmarkPrice;
import com.finvest.backend.domain.DatedValueId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface BenchmarkPriceRepository extends JpaRepository<BenchmarkPrice, DatedValueId> {
    @Query("select p from BenchmarkPrice p where p.ownerId = :bid order by p.date asc")
    List<BenchmarkPrice> findSeries(@Param("bid") Integer benchmarkId);
}
