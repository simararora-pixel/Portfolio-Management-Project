package com.finvest.backend.repository;

import com.finvest.backend.domain.PortfolioPerformance;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface PortfolioPerformanceRepository extends JpaRepository<PortfolioPerformance, Integer> {
    @Query("select p from PortfolioPerformance p where p.portfolio.id = :pid order by p.date asc, p.id asc")
    List<PortfolioPerformance> findSeries(@Param("pid") Integer portfolioId);

    boolean existsByPortfolioIdAndDate(Integer portfolioId, LocalDate date);
}
