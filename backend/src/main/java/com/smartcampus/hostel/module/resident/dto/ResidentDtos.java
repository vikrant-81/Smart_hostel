package com.smartcampus.hostel.module.resident.dto;

import jakarta.validation.constraints.*;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

public class ResidentDtos {

    @Data
    public static class CreateResidentRequest {
        @NotBlank private String residentCode;
        @NotBlank private String firstName;
        @NotBlank private String lastName;
        @NotBlank @Email private String email;
        @NotBlank private String phone;
        @NotBlank private String gender;
        private LocalDate dateOfBirth;
        @Min(1) @Max(4) private int academicYear;
        @NotBlank private String program;
        @NotBlank private String department;
        @NotBlank private String rollNumber;
        @NotBlank private String guardianName;
        @NotBlank private String guardianPhone;
        private String emergencyContact;
        private String address;
        private LocalDate admissionDate;
        private Long assignedHostelId;
        private boolean createLoginAccount = true;
        private String initialPassword;
    }

    @Data
    public static class UpdateResidentRequest {
        @NotBlank private String firstName;
        @NotBlank private String lastName;
        @NotBlank private String phone;
        @Min(1) @Max(4) private int academicYear;
        @NotBlank private String program;
        @NotBlank private String department;
        @NotBlank private String guardianName;
        @NotBlank private String guardianPhone;
        private String emergencyContact;
        private String address;
        private String eligibilityStatus;
        private Long assignedHostelId;
    }

    @Data
    @Builder
    public static class ResidentDto {
        private Long id;
        private Long userId;
        private String residentCode;
        private String firstName;
        private String lastName;
        private String fullName;
        private String email;
        private String phone;
        private String gender;
        private LocalDate dateOfBirth;
        private int academicYear;
        private String program;
        private String department;
        private String rollNumber;
        private String guardianName;
        private String guardianPhone;
        private String emergencyContact;
        private String address;
        private String eligibilityStatus;
        private LocalDate admissionDate;
        private Long assignedHostelId;
        private String activeHostelName;
        private String activeRoomNumber;
        private String activeBedNumber;
    }

    @Data
    public static class MarkAttendanceRequest {
        @NotNull private Long residentId;
        @NotNull private LocalDate attendanceDate;
        @NotBlank private String status;
        private String remarks;
    }

    @Data
    @Builder
    public static class AttendanceDto {
        private Long id;
        private Long residentId;
        private String residentCode;
        private String residentName;
        private LocalDate attendanceDate;
        private String status;
        private String remarks;
        private Instant markedAt;
    }

    @Data
    public static class CreateLeaveRequest {
        @NotBlank private String leaveType;
        @NotBlank private String reason;
        @NotNull private LocalDate startDate;
        @NotNull private LocalDate endDate;
        private boolean submitImmediately = true;
    }

    @Data
    public static class ReviewDecisionRequest {
        @NotBlank private String decision; // APPROVED, REJECTED, UNDER_REVIEW
        private String comment;
    }

    @Data
    @Builder
    public static class LeaveRequestDto {
        private Long id;
        private Long residentId;
        private String residentCode;
        private String residentName;
        private String leaveType;
        private String reason;
        private LocalDate startDate;
        private LocalDate endDate;
        private String status;
        private Long reviewerId;
        private String reviewComment;
        private Instant reviewedAt;
        private Instant createdAt;
    }

    @Data
    public static class CreateOutpassRequest {
        @NotBlank private String purpose;
        @NotBlank private String destination;
        @NotNull private LocalDateTime expectedDeparture;
        @NotNull private LocalDateTime expectedReturn;
    }

    @Data
    @Builder
    public static class OutpassDto {
        private Long id;
        private Long residentId;
        private String residentCode;
        private String residentName;
        private String outpassCode;
        private String purpose;
        private String destination;
        private LocalDateTime expectedDeparture;
        private LocalDateTime expectedReturn;
        private Instant actualExitAt;
        private Instant actualReturnAt;
        private String status;
        private Long approvedBy;
        private String approvalComment;
        private Instant approvedAt;
        private Long exitVerifiedBy;
        private Long returnVerifiedBy;
        private Instant createdAt;
    }
}
