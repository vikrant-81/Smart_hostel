package com.smartcampus.hostel.module.finance.entity;

import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "receipts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Receipt {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "receipt_number", nullable = false, unique = true, length = 50)
    private String receiptNumber;
    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "payment_id", nullable = false, unique = true)
    private Payment payment;
    @Column(name = "resident_id", nullable = false)
    private Long residentId;
    @Column(name = "fee_record_id", nullable = false)
    private Long feeRecordId;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(name = "issued_by", nullable = false)
    private Long issuedBy;
    @Column(name = "issued_at", nullable = false)
    @Builder.Default
    private Instant issuedAt = Instant.now();
    @Column(length = 255)
    private String notes;
}
