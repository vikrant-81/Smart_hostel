package com.smartcampus.hostel.module.finance.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.finance.entity.*;
import com.smartcampus.hostel.module.finance.service.FinanceService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class FinanceController {

    private final FinanceService financeService;

    @GetMapping("/api/fees/types")
    @PreAuthorize("hasAnyAuthority('FINANCE:MANAGE','FINANCE:VIEW_SUMMARY','FINANCE:VIEW_OWN')")
    public ApiResponse<List<FeeType>> feeTypes() {
        return ApiResponse.ok(financeService.listFeeTypes());
    }

    @PostMapping("/api/fees/types")
    @PreAuthorize("hasAuthority('FINANCE:MANAGE')")
    public ApiResponse<FeeType> createFeeType(@Valid @RequestBody CreateFeeTypeReq req) {
        return ApiResponse.ok("Fee type created", financeService.createFeeType(
                req.code, req.name, req.category, req.defaultAmount, req.description));
    }

    @GetMapping("/api/fees")
    @PreAuthorize("hasAnyAuthority('FINANCE:MANAGE','FINANCE:VIEW_SUMMARY','FINANCE:VIEW_OWN')")
    public ApiResponse<PageResponse<FeeRecord>> listFees(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(PageResponse.from(
                financeService.listFees(status, user, PageRequest.of(page, size))));
    }

    @PostMapping("/api/fees")
    @PreAuthorize("hasAuthority('FINANCE:MANAGE')")
    public ApiResponse<FeeRecord> createFee(@Valid @RequestBody CreateFeeReq req,
                                            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Fee record created", financeService.createFeeRecord(
                req.residentId, req.feeTypeId, req.billingPeriod, req.description, req.amount, req.dueDate, user.getId()));
    }

    @GetMapping("/api/payments")
    @PreAuthorize("hasAnyAuthority('FINANCE:MANAGE','FINANCE:VIEW_OWN')")
    public ApiResponse<List<Payment>> listPayments(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(financeService.listPayments(user));
    }

    @PostMapping("/api/payments")
    @PreAuthorize("hasAuthority('FINANCE:MANAGE')")
    public ApiResponse<Receipt> recordVerifiedPayment(@Valid @RequestBody RecordPaymentReq req,
                                                      @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Payment verified and receipt issued", financeService.recordVerifiedPayment(
                req.feeRecordId, req.amount, req.paymentMethod, req.transactionReference, req.remarks, user.getId()));
    }

    @GetMapping("/api/receipts")
    @PreAuthorize("hasAnyAuthority('FINANCE:MANAGE','FINANCE:VIEW_OWN')")
    public ApiResponse<List<Receipt>> listReceipts(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(financeService.listReceipts(user));
    }

    @Data public static class CreateFeeTypeReq {
        @NotBlank String code; @NotBlank String name; @NotBlank String category;
        @NotNull @DecimalMin("0.01") BigDecimal defaultAmount; String description;
    }
    @Data public static class CreateFeeReq {
        @NotNull Long residentId; @NotNull Long feeTypeId; @NotBlank String billingPeriod;
        String description; BigDecimal amount; @NotNull LocalDate dueDate;
    }
    @Data public static class RecordPaymentReq {
        @NotNull Long feeRecordId; @NotNull @DecimalMin("0.01") BigDecimal amount;
        @NotBlank String paymentMethod; @NotBlank String transactionReference; String remarks;
    }
}
