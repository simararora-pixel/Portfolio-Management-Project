package com.finvest.backend.repository;

import com.finvest.backend.domain.RiskAlert;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface RiskAlertRepository extends JpaRepository<RiskAlert, Integer> {
    @Query("select a from RiskAlert a where a.portfolioId = :pid and a.metric = :metric and a.status = 'OPEN'")
    Optional<RiskAlert> findOpen(@Param("pid") Integer portfolioId, @Param("metric") String metric);

    @Query("""
            select a from RiskAlert a where a.portfolioId in :pids and (:status is null or a.status = :status)
            order by a.createdAt desc, a.id desc
            """)
    List<RiskAlert> findForPortfolios(@Param("pids") Collection<Integer> portfolioIds, @Param("status") String status);

    @Query("select count(a) from RiskAlert a where a.portfolioId in :pids and a.status = 'OPEN'")
    long countOpen(@Param("pids") Collection<Integer> portfolioIds);
}
