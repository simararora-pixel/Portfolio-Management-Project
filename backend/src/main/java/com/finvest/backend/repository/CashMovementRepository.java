package com.finvest.backend.repository;

import com.finvest.backend.domain.CashMovement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CashMovementRepository extends JpaRepository<CashMovement, Integer> {
    List<CashMovement> findByPortfolioIdOrderByCreatedAtAsc(Integer portfolioId);
}
