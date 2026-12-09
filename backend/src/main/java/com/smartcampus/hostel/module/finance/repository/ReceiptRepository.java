package com.smartcampus.hostel.module.finance.repository;

import com.smartcampus.hostel.module.finance.entity.Receipt;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReceiptRepository extends JpaRepository<Receipt, Long> {
    List<Receipt> findByResidentIdOrderByIssuedAtDesc(Long residentId);
    List<Receipt> findAllByOrderByIssuedAtDesc();
}
