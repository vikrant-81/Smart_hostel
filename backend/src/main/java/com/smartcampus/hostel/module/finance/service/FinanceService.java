package com.smartcampus.hostel.module.finance.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.finance.entity.*;
import com.smartcampus.hostel.module.finance.repository.*;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class FinanceService {

    private final FeeTypeRepository feeTypeRepository;
    private final FeeRecordRepository feeRecordRepository;
    private final PaymentRepository paymentRepository;
    private final ReceiptRepository receiptRepository;
    private final ResidentRepository residentRepository;
    private final NotificationService notificationService;
    private final AuditService auditService;

    public List<FeeType> listFeeTypes() { return feeTypeRepository.findAll(); }

    @Transactional
    public FeeType createFeeType(String code, String name, String category, BigDecimal defaultAmount, String description) {
        if (feeTypeRepository.existsByCode(code.trim().toUpperCase())) {
            throw new BusinessException("Fee type code already exists", HttpStatus.CONFLICT);
        }
        return feeTypeRepository.save(FeeType.builder()
                .code(code.trim().toUpperCase())
                .name(name.trim())
                .category(category.toUpperCase())
                .defaultAmount(defaultAmount)
                .description(description)
                .active(true)
                .build());
    }

    public Page<FeeRecord> listFees(String status, CustomUserDetails actor, Pageable pageable) {
        if (actor.hasRole("RESIDENT") && !actor.hasPermission("FINANCE:MANAGE") && !actor.hasPermission("FINANCE:VIEW_SUMMARY")) {
            Resident self = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
            return feeRecordRepository.findByResidentIdOrderByDueDateDesc(self.getId(), pageable);
        }
        if (status != null && !status.isBlank()) {
            return feeRecordRepository.findByStatusOrderByDueDateAsc(status.toUpperCase(), pageable);
        }
        return feeRecordRepository.findAllByOrderByDueDateDesc(pageable);
    }

    @Transactional
    public FeeRecord createFeeRecord(Long residentId, Long feeTypeId, String billingPeriod,
                                     String description, BigDecimal amount, LocalDate dueDate, Long actorId) {
        Resident resident = residentRepository.findById(residentId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
        FeeType feeType = feeTypeRepository.findById(feeTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee type not found"));
        BigDecimal finalAmount = amount != null ? amount : feeType.getDefaultAmount();
        if (finalAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Fee amount must be greater than zero");
        }
        FeeRecord record = feeRecordRepository.save(FeeRecord.builder()
                .resident(resident)
                .feeType(feeType)
                .billingPeriod(billingPeriod.trim())
                .description(description)
                .amount(finalAmount)
                .paidAmount(BigDecimal.ZERO)
                .dueDate(dueDate)
                .status("PENDING")
                .createdBy(actorId)
                .build());

        if (resident.getUser() != null) {
            notificationService.sendToUser(resident.getUser().getId(),
                    "New Fee Due: " + feeType.getName(),
                    "Amount: Rs. " + finalAmount + " due on " + dueDate + " (" + billingPeriod + ").",
                    "FINANCE", "FeeRecord", record.getId(), actorId);
        }
        auditService.logSuccess("FINANCE", "CREATE_FEE_RECORD", "FeeRecord", record.getId(),
                "{\"residentId\":" + residentId + ",\"amount\":" + finalAmount + "}");
        return record;
    }

    /**
     * Verifiable administrative payment workflow (Report Ch. 4 & 5).
     * Online gateway auto-verification is future scope; only FINANCE:MANAGE staff can record verified payments.
     */
    @Transactional
    public Receipt recordVerifiedPayment(Long feeRecordId, BigDecimal amount, String paymentMethod,
                                         String transactionReference, String remarks, Long financeUserId) {
        FeeRecord fee = feeRecordRepository.findById(feeRecordId)
                .orElseThrow(() -> new ResourceNotFoundException("Fee record not found"));
        if ("PAID".equals(fee.getStatus()) || "WAIVED".equals(fee.getStatus())) {
            throw new BusinessException("Fee record is already settled (" + fee.getStatus() + ")");
        }
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("Payment amount must be positive");
        }
        BigDecimal remaining = fee.getAmount().subtract(fee.getPaidAmount());
        if (amount.compareTo(remaining) > 0) {
            throw new BusinessException("Payment amount (" + amount + ") exceeds remaining due (" + remaining + ")");
        }

        Instant now = Instant.now();
        Payment payment = paymentRepository.save(Payment.builder()
                .feeRecord(fee)
                .residentId(fee.getResident().getId())
                .amount(amount)
                .paymentMethod(paymentMethod.toUpperCase())
                .transactionReference(transactionReference.trim())
                .verificationStatus("VERIFIED")
                .verifiedBy(financeUserId)
                .verifiedAt(now)
                .remarks(remarks)
                .paidAt(now)
                .build());

        BigDecimal newPaid = fee.getPaidAmount().add(amount);
        fee.setPaidAmount(newPaid);
        fee.setStatus(newPaid.compareTo(fee.getAmount()) >= 0 ? "PAID" : "PARTIAL");
        feeRecordRepository.save(fee);

        String receiptNumber = "RCPT-" + System.currentTimeMillis() % 10000000;
        Receipt receipt = receiptRepository.save(Receipt.builder()
                .receiptNumber(receiptNumber)
                .payment(payment)
                .residentId(fee.getResident().getId())
                .feeRecordId(fee.getId())
                .amount(amount)
                .issuedBy(financeUserId)
                .issuedAt(now)
                .notes("Verified payment via " + payment.getPaymentMethod() + " (Ref: " + payment.getTransactionReference() + ")")
                .build());

        if (fee.getResident().getUser() != null) {
            notificationService.sendToUser(fee.getResident().getUser().getId(),
                    "Payment Verified & Receipt Issued",
                    "Receipt " + receiptNumber + " for Rs. " + amount + " has been issued. Status: " + fee.getStatus(),
                    "FINANCE", "Receipt", receipt.getId(), financeUserId);
        }

        auditService.logSuccess("FINANCE", "RECORD_VERIFIED_PAYMENT", "Payment", payment.getId(),
                "{\"receipt\":\"" + receiptNumber + "\",\"amount\":" + amount + "}");
        return receipt;
    }

    public List<Payment> listPayments(CustomUserDetails actor) {
        if (actor.hasRole("RESIDENT") && !actor.hasPermission("FINANCE:MANAGE")) {
            Resident self = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
            return paymentRepository.findByResidentIdOrderByPaidAtDesc(self.getId());
        }
        return paymentRepository.findAllByOrderByPaidAtDesc();
    }

    public List<Receipt> listReceipts(CustomUserDetails actor) {
        if (actor.hasRole("RESIDENT") && !actor.hasPermission("FINANCE:MANAGE")) {
            Resident self = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
            return receiptRepository.findByResidentIdOrderByIssuedAtDesc(self.getId());
        }
        return receiptRepository.findAllByOrderByIssuedAtDesc();
    }
}
