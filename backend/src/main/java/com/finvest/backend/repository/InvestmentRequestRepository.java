package com.finvest.backend.repository;

import com.finvest.backend.domain.InvestmentRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface InvestmentRequestRepository extends JpaRepository<InvestmentRequest, Integer> {
    @Query("""
            select r from InvestmentRequest r join fetch r.portfolio p join fetch p.owner join fetch r.requestedBy
            where p.id in :pids and (:status is null or r.status = :status)
            order by r.createdAt desc, r.id desc
            """)
    List<InvestmentRequest> findForPortfolios(@Param("pids") Collection<Integer> portfolioIds,
                                              @Param("status") String status);

    @Query("select count(r) from InvestmentRequest r where r.portfolio.id in :pids and r.status = 'PENDING'")
    long countPending(@Param("pids") Collection<Integer> portfolioIds);
}
