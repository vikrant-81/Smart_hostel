package com.smartcampus.hostel.module.medical.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public class MedicalDtos {

    @Data
    public static class PrescriptionItemRequest {
        private Long medicineId;
        @NotBlank private String medicineName;
        @NotBlank private String dosage;
        @NotBlank private String frequency;
        @Min(1) private int durationDays;
        @Min(0) private int quantityDispensed;
        private String instructions;
    }

    @Data
    public static class CreateMedicalVisitRequest {
        @NotNull private Long residentId;
        @NotBlank private String symptoms;
        @NotBlank private String diagnosis;
        private boolean emergency;
        private String clinicalNotes;
        private String residentSummary;
        private List<PrescriptionItemRequest> prescriptions;
    }

    @Data
    public static class CreateMedicineRequest {
        @NotBlank private String medicineCode;
        @NotBlank private String name;
        @NotBlank private String category;
        @NotBlank private String unit;
        @Min(0) private int initialStock;
        @Min(0) private int reorderLevel = 10;
        private String batchNumber;
        private LocalDate expiryDate;
        private BigDecimal unitCost = BigDecimal.ZERO;
    }

    @Data
    public static class StockMovementRequest {
        @NotBlank private String movementType; // IN, OUT, ADJUSTMENT, EXPIRED
        @Min(1) private int quantity;
        private String remarks;
    }

    @Data
    @Builder
    public static class PrescriptionDto {
        private Long id;
        private Long medicineId;
        private String medicineName;
        private String dosage;
        private String frequency;
        private int durationDays;
        private int quantityDispensed;
        private String instructions;
    }

    @Data
    @Builder
    public static class MedicalVisitDto {
        private Long id;
        private Long residentId;
        private String residentCode;
        private String residentName;
        private String visitCode;
        private Instant visitDate;
        private String symptoms;
        private String diagnosis;
        private boolean emergency;
        private String clinicalNotes; // Redacted for residents
        private String residentSummary;
        private Long treatedBy;
        private List<PrescriptionDto> prescriptions;
    }

    @Data
    @Builder
    public static class MedicineDto {
        private Long id;
        private String medicineCode;
        private String name;
        private String category;
        private String unit;
        private int currentStock;
        private int reorderLevel;
        private String batchNumber;
        private LocalDate expiryDate;
        private BigDecimal unitCost;
        private String status;
        private boolean lowStockAlert;
        private boolean expiringSoonAlert;
    }
}
