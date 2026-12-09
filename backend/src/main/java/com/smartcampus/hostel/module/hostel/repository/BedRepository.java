package com.smartcampus.hostel.module.hostel.repository;

import com.smartcampus.hostel.module.hostel.entity.Bed;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface BedRepository extends JpaRepository<Bed, Long> {
    List<Bed> findByRoomIdOrderByBedNumberAsc(Long roomId);
    List<Bed> findByRoomFloorBuildingHostelIdAndStatus(Long hostelId, String status);
    long countByStatus(String status);
    long countByRoomFloorBuildingHostelId(Long hostelId);
    long countByRoomFloorBuildingHostelIdAndStatus(Long hostelId, String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT b FROM Bed b WHERE b.id = :id")
    Optional<Bed> findByIdForUpdate(@Param("id") Long id);
}
