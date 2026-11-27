package com.finvest.backend.repository;

import com.finvest.backend.domain.Holding;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface HoldingRepository extends JpaRepository<Holding, Integer> {
    @Query("select h from Holding h join fetch h.asset where h.portfolio.id = :pid order by h.asset.ticker")
    List<Holding> findByPortfolio(@Param("pid") Integer portfolioId);

    @Query("select h from Holding h join fetch h.asset where h.portfolio.id in :pids")
    List<Holding> findByPortfolios(@Param("pids") Collection<Integer> portfolioIds);

    @Query("select h from Holding h where h.portfolio.id = :pid and h.asset.id = :aid")
    Optional<Holding> findOne(@Param("pid") Integer portfolioId, @Param("aid") Integer assetId);

    @Query("select distinct h.portfolio.id from Holding h where h.asset.id = :aid")
    List<Integer> portfolioIdsHolding(@Param("aid") Integer assetId);
}
