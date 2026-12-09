package com.smartcampus.hostel.module.asset.repository;

import com.smartcampus.hostel.module.asset.entity.Asset;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AssetRepository extends JpaRepository<Asset, Long> {
    boolean existsByAssetCode(String assetCode);
    Page<Asset> findByLifecycleStatusOrderByIdDesc(String lifecycleStatus, Pageable pageable);
    long countByLifecycleStatus(String lifecycleStatus);
}
