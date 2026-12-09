package com.smartcampus.hostel.module.finance.repository;

import com.smartcampus.hostel.module.finance.entity.Payment;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PaymentRepository extends JpaRepository<Payment, Long> {
    List<Payment> findByResidentIdOrderByPaidAtDesc(Long residentId);
    List<Payment> findAllByOrderByPaidAtDesc();
}
