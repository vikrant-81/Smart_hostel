package com.smartcampus.hostel.module.finance.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "payments")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Payment {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "fee_record_id", nullable = false)
    private FeeRecord feeRecord;
    @Column(name = "resident_id", nullable = false)
    private Long residentId;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(name = "payment_method", nullable = false, length = 40)
    private String paymentMethod; // CASH, BANK_TRANSFER, UPI_MANUAL, DD_CHEQUE, CHALLAN
    @Column(name = "transaction_reference", nullable = false, length = 120)
    private String transactionReference;
    @Column(name = "verification_status", nullable = false, length = 30)
    @Builder.Default
    private String verificationStatus = "VERIFIED";
    @Column(name = "verified_by", nullable = false)
    private Long verifiedBy;
    @Column(name = "verified_at", nullable = false)
    private Instant verifiedAt;
    @Column(length = 255)
    private String remarks;
    @Column(name = "paid_at", nullable = false)
    @Builder.Default
    private Instant paidAt = Instant.now();
    @Column(name = "created_at", nullable = false, updatable = false)
    @Builder.Default
    private Instant createdAt = Instant.now();
}
