package com.finvest.backend.repository;

import com.finvest.backend.domain.Trade;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;

public interface TradeRepository extends JpaRepository<Trade, Integer> {
    @Query(value = "select t from Trade t join fetch t.asset where t.portfolio.id = :pid order by t.date desc, t.id desc",
           countQuery = "select count(t) from Trade t where t.portfolio.id = :pid")
    Page<Trade> findByPortfolio(@Param("pid") Integer portfolioId, Pageable pageable);

    @Query("select t from Trade t join fetch t.asset where t.portfolio.id = :pid order by t.date desc, t.id desc")
    List<Trade> findAllByPortfolio(@Param("pid") Integer portfolioId);

    @Query("select t from Trade t join fetch t.asset join fetch t.portfolio where t.portfolio.id in :pids order by t.date desc, t.id desc")
    List<Trade> findRecent(@Param("pids") Collection<Integer> portfolioIds, Pageable pageable);

    @Query("select t from Trade t join fetch t.asset join fetch t.portfolio order by t.date desc, t.id desc")
    List<Trade> findRecentAll(Pageable pageable);
}
