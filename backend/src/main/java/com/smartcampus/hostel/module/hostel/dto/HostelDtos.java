package com.smartcampus.hostel.module.hostel.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Builder;
import lombok.Data;

import java.time.Instant;
import java.util.List;

public class HostelDtos {

    @Data
    public static class CreateHostelRequest {
        @NotBlank private String code;
        @NotBlank private String name;
        @NotBlank private String hostelType;
        private String address;
        private Long wardenUserId;
    }

    @Data
    public static class CreateBuildingRequest {
        @NotNull private Long hostelId;
        @NotBlank private String code;
        @NotBlank private String name;
        @Min(1) private int totalFloors = 1;
    }

    @Data
    public static class CreateFloorRequest {
        @NotNull private Long buildingId;
        private int floorNumber;
        @NotBlank private String name;
    }

    @Data
    public static class CreateRoomRequest {
        @NotNull private Long floorId;
        @NotBlank private String roomNumber;
        @NotBlank private String roomType = "DOUBLE";
        @Min(1) private int capacity;
        private String amenities;
        private boolean autoCreateBeds = true;
    }

    @Data
    public static class CreateBedRequest {
        @NotNull private Long roomId;
        @NotBlank private String bedNumber;
    }

    @Data
    public static class AllocateBedRequest {
        @NotNull private Long residentId;
        @NotNull private Long bedId;
        private String notes;
    }

    @Data
    public static class TransferBedRequest {
        @NotNull private Long residentId;
        @NotNull private Long newBedId;
        @NotBlank private String reason;
    }

    @Data
    public static class VacateBedRequest {
        private String reason;
    }

    @Data
    @Builder
    public static class HostelSummaryDto {
        private Long id;
        private String code;
        private String name;
        private String hostelType;
        private String address;
        private Long wardenUserId;
        private String status;
        private long totalBeds;
        private long occupiedBeds;
        private long availableBeds;
        private long maintenanceBeds;
        private double occupancyPercentage;
    }

    @Data
    @Builder
    public static class BedDto {
        private Long id;
        private Long roomId;
        private String roomNumber;
        private Long floorId;
        private String floorName;
        private Long buildingId;
        private String buildingName;
        private Long hostelId;
        private String hostelName;
        private String bedNumber;
        private String status;
        private Long activeResidentId;
        private String activeResidentName;
        private String activeResidentCode;
    }

    @Data
    @Builder
    public static class RoomTreeDto {
        private Long id;
        private String roomNumber;
        private String roomType;
        private int capacity;
        private String status;
        private String amenities;
        private List<BedDto> beds;
    }

    @Data
    @Builder
    public static class FloorTreeDto {
        private Long id;
        private int floorNumber;
        private String name;
        private String status;
        private List<RoomTreeDto> rooms;
    }

    @Data
    @Builder
    public static class BuildingTreeDto {
        private Long id;
        private String code;
        private String name;
        private int totalFloors;
        private String status;
        private List<FloorTreeDto> floors;
    }

    @Data
    @Builder
    public static class HostelMapDto {
        private HostelSummaryDto hostel;
        private List<BuildingTreeDto> buildings;
    }

    @Data
    @Builder
    public static class AllocationDto {
        private Long id;
        private Long residentId;
        private String residentCode;
        private String residentName;
        private Long bedId;
        private String bedNumber;
        private Long roomId;
        private String roomNumber;
        private Long hostelId;
        private String hostelName;
        private String status;
        private Instant allocatedAt;
        private Instant vacatedAt;
        private String transferReason;
        private Long previousAllocationId;
    }
}
