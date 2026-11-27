package com.finvest.backend.repository;

import com.finvest.backend.domain.AssetCategory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetCategoryRepository extends JpaRepository<AssetCategory, String> {
}
