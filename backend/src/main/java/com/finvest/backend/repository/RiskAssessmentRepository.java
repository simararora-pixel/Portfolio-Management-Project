package com.finvest.backend.repository;

import com.finvest.backend.domain.RiskAssessment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface RiskAssessmentRepository extends JpaRepository<RiskAssessment, Integer> {
    @Query("select r from RiskAssessment r where r.portfolio.id = :pid order by r.assessmentDate desc, r.id desc")
    List<RiskAssessment> findByPortfolio(@Param("pid") Integer portfolioId);
}
