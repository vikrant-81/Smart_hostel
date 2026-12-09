package com.smartcampus.hostel.module.finance.entity;

import com.smartcampus.hostel.common.BaseEntity;
import com.smartcampus.hostel.module.resident.entity.Resident;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "fee_records")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FeeRecord extends BaseEntity {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "resident_id", nullable = false)
    private Resident resident;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "fee_type_id", nullable = false)
    private FeeType feeType;
    @Column(name = "billing_period", nullable = false, length = 50)
    private String billingPeriod;
    @Column(length = 255)
    private String description;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;
    @Column(name = "paid_amount", nullable = false, precision = 12, scale = 2)
    @Builder.Default
    private BigDecimal paidAmount = BigDecimal.ZERO;
    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;
    @Column(nullable = false, length = 30)
    @Builder.Default
    private String status = "PENDING"; // PENDING, PARTIAL, PAID, OVERDUE, WAIVED
    @Column(name = "created_by")
    private Long createdBy;
}
