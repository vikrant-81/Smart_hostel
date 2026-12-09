package com.smartcampus.hostel.module.asset.repository;

import com.smartcampus.hostel.module.asset.entity.AssetMaintenance;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AssetMaintenanceRepository extends JpaRepository<AssetMaintenance, Long> {
    List<AssetMaintenance> findByAssetIdOrderByMaintenanceDateDesc(Long assetId);
}
