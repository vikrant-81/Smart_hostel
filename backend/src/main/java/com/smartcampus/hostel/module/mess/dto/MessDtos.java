package com.smartcampus.hostel.module.mess.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

public class MessDtos {

    @Data
    public static class CreateMenuRequest {
        @NotNull private LocalDate menuDate;
        private Long hostelId;
        @NotBlank private String title;
        private boolean holidayFlag;
        private String holidayNote;
        private boolean published = true;
    }

    @Data
    public static class CreateMealRequest {
        @NotNull private Long menuId;
        @NotBlank private String mealType; // BREAKFAST, LUNCH, SNACKS, DINNER
        @NotBlank private String itemsDescription;
        @NotNull private LocalTime startTime;
        @NotNull private LocalTime endTime;
        @NotNull private LocalDateTime selectionDeadline;
        private Integer caloriesApprox;
    }

    @Data
    public static class MealSelectionRequest {
        @NotNull private Long mealId;
        private Long residentId; // optional for staff override
        private boolean cancel;
    }

    @Data
    public static class UpdateMealCountQuantitiesRequest {
        @Min(0) private int preparedQuantity;
        @Min(0) private int servedQuantity;
    }

    @Data
    public static class CreateWastageRequest {
        @NotNull private Long mealId;
        @NotNull @DecimalMin("0.00") private BigDecimal preparedKg;
        @NotNull @DecimalMin("0.00") private BigDecimal servedKg;
        @NotNull @DecimalMin("0.00") private BigDecimal wastageKg;
        private String reason;
    }

    @Data
    public static class UpdatePreferenceRequest {
        @NotBlank private String dietaryType;
        private String allergies;
        private String notes;
    }

    @Data
    @Builder
    public static class MealDto {
        private Long id;
        private Long menuId;
        private LocalDate mealDate;
        private String mealType;
        private String itemsDescription;
        private LocalTime startTime;
        private LocalTime endTime;
        private LocalDateTime selectionDeadline;
        private Integer caloriesApprox;
        private int selectedCount;
        private int preparedQuantity;
        private int servedQuantity;
        private String mySelectionStatus;
        private boolean deadlinePassed;
    }

    @Data
    @Builder
    public static class MenuDto {
        private Long id;
        private LocalDate menuDate;
        private Long hostelId;
        private String title;
        private boolean holidayFlag;
        private String holidayNote;
        private boolean published;
        private List<MealDto> meals;
    }

    @Data
    @Builder
    public static class MealSelectionDto {
        private Long id;
        private Long mealId;
        private Long residentId;
        private String residentCode;
        private String residentName;
        private LocalDate mealDate;
        private String mealType;
        private String status;
        private boolean overrideByStaff;
        private Instant selectedAt;
    }

    @Data
    @Builder
    public static class WastageDto {
        private Long id;
        private Long mealId;
        private LocalDate mealDate;
        private String mealType;
        private BigDecimal preparedKg;
        private BigDecimal servedKg;
        private BigDecimal wastageKg;
        private BigDecimal wastagePercentage;
        private String reason;
        private Instant recordedAt;
    }
}
