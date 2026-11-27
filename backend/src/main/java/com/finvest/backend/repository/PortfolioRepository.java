package com.finvest.backend.repository;

import com.finvest.backend.domain.Portfolio;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface PortfolioRepository extends JpaRepository<Portfolio, Integer> {
    @Query("select p from Portfolio p left join fetch p.owner order by p.id")
    List<Portfolio> findAllWithOwner();

    @Query("select p from Portfolio p left join fetch p.owner where p.owner.id in :ownerIds order by p.id")
    List<Portfolio> findByOwnerIds(@Param("ownerIds") Collection<Integer> ownerIds);

    @Query("select p from Portfolio p left join fetch p.owner where p.id = :id")
    Optional<Portfolio> findWithOwner(@Param("id") Integer id);

    /** Row lock so two simultaneous trades can't both spend the same cash. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Portfolio p where p.id = :id")
    Optional<Portfolio> lockById(@Param("id") Integer id);

    long countByOwnerId(Integer ownerId);
}
