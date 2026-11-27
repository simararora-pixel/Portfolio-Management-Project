package com.finvest.backend.repository;

import com.finvest.backend.domain.RebalanceProposal;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RebalanceProposalRepository extends JpaRepository<RebalanceProposal, Integer> {
    List<RebalanceProposal> findByPortfolioIdOrderByCreatedAtDesc(Integer portfolioId);
}
