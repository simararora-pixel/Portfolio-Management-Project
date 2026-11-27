package com.finvest.backend.repository;

import com.finvest.backend.domain.RiskLimit;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface RiskLimitRepository extends JpaRepository<RiskLimit, Integer> {
    @Query("select l from RiskLimit l where l.portfolioId is null order by l.metric")
    List<RiskLimit> findGlobal();

    @Query("select l from RiskLimit l where l.portfolioId = :pid order by l.metric")
    List<RiskLimit> findForPortfolio(@Param("pid") Integer portfolioId);

    @Query("select l from RiskLimit l where l.portfolioId is null and l.metric = :metric")
    Optional<RiskLimit> findGlobalMetric(@Param("metric") String metric);

    @Query("select l from RiskLimit l where l.portfolioId = :pid and l.metric = :metric")
    Optional<RiskLimit> findPortfolioMetric(@Param("pid") Integer portfolioId, @Param("metric") String metric);
}
