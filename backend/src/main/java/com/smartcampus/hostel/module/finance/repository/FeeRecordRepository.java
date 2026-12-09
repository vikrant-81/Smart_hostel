package com.smartcampus.hostel.module.finance.repository;

import com.smartcampus.hostel.module.finance.entity.FeeRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.math.BigDecimal;
import java.util.List;

public interface FeeRecordRepository extends JpaRepository<FeeRecord, Long> {
    Page<FeeRecord> findByResidentIdOrderByDueDateDesc(Long residentId, Pageable pageable);
    Page<FeeRecord> findByStatusOrderByDueDateAsc(String status, Pageable pageable);
    Page<FeeRecord> findAllByOrderByDueDateDesc(Pageable pageable);
    List<FeeRecord> findByStatusIn(List<String> statuses);

    @Query("SELECT COALESCE(SUM(f.amount), 0) FROM FeeRecord f WHERE f.status <> 'WAIVED'")
    BigDecimal sumTotalBilled();

    @Query("SELECT COALESCE(SUM(f.paidAmount), 0) FROM FeeRecord f WHERE f.status <> 'WAIVED'")
    BigDecimal sumTotalCollected();
}
