package com.finvest.backend.repository;

import com.finvest.backend.domain.AssetPrice;
import com.finvest.backend.domain.DatedValueId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface AssetPriceRepository extends JpaRepository<AssetPrice, DatedValueId> {
    @Query("""
            select p from AssetPrice p where p.ownerId = :aid and p.date >= :from and p.date <= :to
            order by p.date asc
            """)
    List<AssetPrice> findBetween(@Param("aid") Integer assetId, @Param("from") LocalDate from, @Param("to") LocalDate to);

    /** Open-ended range: a null bound means "no limit". */
    default List<AssetPrice> findSeries(Integer assetId, LocalDate from, LocalDate to) {
        return findBetween(assetId, from == null ? LocalDate.of(1900, 1, 1) : from, to == null ? LocalDate.of(9999, 12, 31) : to);
    }

    long countByOwnerId(Integer assetId);
}
