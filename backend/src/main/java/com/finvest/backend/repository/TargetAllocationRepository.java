package com.finvest.backend.repository;

import com.finvest.backend.domain.TargetAllocation;
import com.finvest.backend.domain.TargetAllocationId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface TargetAllocationRepository extends JpaRepository<TargetAllocation, TargetAllocationId> {
    List<TargetAllocation> findByPortfolioId(Integer portfolioId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TargetAllocation t where t.portfolioId = :pid")
    void deleteForPortfolio(@Param("pid") Integer portfolioId);
}
