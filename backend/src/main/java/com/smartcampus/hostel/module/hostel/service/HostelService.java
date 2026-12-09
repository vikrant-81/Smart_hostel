package com.smartcampus.hostel.module.hostel.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.hostel.dto.HostelDtos.*;
import com.smartcampus.hostel.module.hostel.entity.*;
import com.smartcampus.hostel.module.hostel.repository.*;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.*;

@Service
@RequiredArgsConstructor
public class HostelService {

    private final HostelRepository hostelRepository;
    private final BuildingRepository buildingRepository;
    private final FloorRepository floorRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final RoomAllocationRepository allocationRepository;
    private final ResidentRepository residentRepository;
    private final AuditService auditService;
    private final NotificationService notificationService;

    public List<HostelSummaryDto> listHostels() {
        return hostelRepository.findAll().stream().map(this::toSummary).toList();
    }

    @Transactional
    public HostelSummaryDto createHostel(CreateHostelRequest req) {
        if (hostelRepository.existsByCode(req.getCode())) {
            throw new BusinessException("Hostel code already exists", HttpStatus.CONFLICT);
        }
        Hostel h = hostelRepository.save(Hostel.builder()
                .code(req.getCode().trim().toUpperCase())
                .name(req.getName().trim())
                .hostelType(req.getHostelType().toUpperCase())
                .address(req.getAddress())
                .wardenUserId(req.getWardenUserId())
                .status("ACTIVE")
                .build());
        auditService.logSuccess("HOSTEL", "CREATE_HOSTEL", "Hostel", h.getId(), "{\"code\":\"" + h.getCode() + "\"}");
        return toSummary(h);
    }

    @Transactional
    public Building createBuilding(CreateBuildingRequest req) {
        Hostel hostel = hostelRepository.findById(req.getHostelId())
                .orElseThrow(() -> new ResourceNotFoundException("Hostel not found"));
        Building b = buildingRepository.save(Building.builder()
                .hostel(hostel)
                .code(req.getCode().trim().toUpperCase())
                .name(req.getName().trim())
                .totalFloors(req.getTotalFloors())
                .status("ACTIVE")
                .build());
        auditService.logSuccess("HOSTEL", "CREATE_BUILDING", "Building", b.getId(), "{\"code\":\"" + b.getCode() + "\"}");
        return b;
    }

    @Transactional
    public Floor createFloor(CreateFloorRequest req) {
        Building building = buildingRepository.findById(req.getBuildingId())
                .orElseThrow(() -> new ResourceNotFoundException("Building not found"));
        Floor f = floorRepository.save(Floor.builder()
                .building(building)
                .floorNumber(req.getFloorNumber())
                .name(req.getName().trim())
                .status("ACTIVE")
                .build());
        return f;
    }

    @Transactional
    public Room createRoom(CreateRoomRequest req) {
        Floor floor = floorRepository.findById(req.getFloorId())
                .orElseThrow(() -> new ResourceNotFoundException("Floor not found"));
        Room room = roomRepository.save(Room.builder()
                .floor(floor)
                .roomNumber(req.getRoomNumber().trim())
                .roomType(req.getRoomType().toUpperCase())
                .capacity(req.getCapacity())
                .amenities(req.getAmenities())
                .status("ACTIVE")
                .build());
        if (req.isAutoCreateBeds()) {
            for (int i = 1; i <= req.getCapacity(); i++) {
                bedRepository.save(Bed.builder()
                        .room(room)
                        .bedNumber("B" + i)
                        .status("AVAILABLE")
                        .build());
            }
            syncHostelCapacity(floor.getBuilding().getHostel());
        }
        auditService.logSuccess("HOSTEL", "CREATE_ROOM", "Room", room.getId(), "{\"roomNumber\":\"" + room.getRoomNumber() + "\"}");
        return room;
    }

    @Transactional
    public Bed createBed(CreateBedRequest req) {
        Room room = roomRepository.findById(req.getRoomId())
                .orElseThrow(() -> new ResourceNotFoundException("Room not found"));
        long currentCount = bedRepository.findByRoomIdOrderByBedNumberAsc(room.getId()).size();
        if (currentCount >= room.getCapacity()) {
            throw new BusinessException("Cannot exceed room capacity of " + room.getCapacity());
        }
        Bed bed = bedRepository.save(Bed.builder()
                .room(room)
                .bedNumber(req.getBedNumber().trim())
                .status("AVAILABLE")
                .build());
        syncHostelCapacity(room.getFloor().getBuilding().getHostel());
        return bed;
    }

    @Transactional
    public Bed updateBedStatus(Long bedId, String status) {
        Bed bed = bedRepository.findById(bedId)
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found"));
        if ("OCCUPIED".equals(bed.getStatus()) && !"OCCUPIED".equals(status)) {
            throw new BusinessException("Cannot change status of an occupied bed directly; vacate allocation first");
        }
        bed.setStatus(status.toUpperCase());
        return bedRepository.save(bed);
    }

    public HostelMapDto getHostelMap(Long hostelId) {
        Hostel hostel = hostelRepository.findById(hostelId)
                .orElseThrow(() -> new ResourceNotFoundException("Hostel not found"));
        Map<Long, RoomAllocation> activeByBed = new HashMap<>();
        allocationRepository.findAll().stream()
                .filter(a -> "ACTIVE".equals(a.getStatus()) && a.getHostel().getId().equals(hostelId))
                .forEach(a -> activeByBed.put(a.getBed().getId(), a));

        List<BuildingTreeDto> buildingDtos = buildingRepository.findByHostelIdOrderByCodeAsc(hostelId).stream()
                .map(b -> {
                    List<FloorTreeDto> floorDtos = floorRepository.findByBuildingIdOrderByFloorNumberAsc(b.getId()).stream()
                            .map(f -> {
                                List<RoomTreeDto> roomDtos = roomRepository.findByFloorIdOrderByRoomNumberAsc(f.getId()).stream()
                                        .map(r -> {
                                            List<BedDto> bedDtos = bedRepository.findByRoomIdOrderByBedNumberAsc(r.getId()).stream()
                                                    .map(bed -> toBedDto(bed, activeByBed.get(bed.getId())))
                                                    .toList();
                                            return RoomTreeDto.builder()
                                                    .id(r.getId())
                                                    .roomNumber(r.getRoomNumber())
                                                    .roomType(r.getRoomType())
                                                    .capacity(r.getCapacity())
                                                    .status(r.getStatus())
                                                    .amenities(r.getAmenities())
                                                    .beds(bedDtos)
                                                    .build();
                                        }).toList();
                                return FloorTreeDto.builder()
                                        .id(f.getId())
                                        .floorNumber(f.getFloorNumber())
                                        .name(f.getName())
                                        .status(f.getStatus())
                                        .rooms(roomDtos)
                                        .build();
                            }).toList();
                    return BuildingTreeDto.builder()
                            .id(b.getId())
                            .code(b.getCode())
                            .name(b.getName())
                            .totalFloors(b.getTotalFloors())
                            .status(b.getStatus())
                            .floors(floorDtos)
                            .build();
                }).toList();

        return HostelMapDto.builder()
                .hostel(toSummary(hostel))
                .buildings(buildingDtos)
                .build();
    }

    public List<BedDto> listAvailableBeds(Long hostelId) {
        List<Bed> beds = hostelId != null
                ? bedRepository.findByRoomFloorBuildingHostelIdAndStatus(hostelId, "AVAILABLE")
                : bedRepository.findAll().stream().filter(b -> "AVAILABLE".equals(b.getStatus())).toList();
        return beds.stream().map(b -> toBedDto(b, null)).toList();
    }

    /**
     * Critical Algorithm: AllocateBed(resident, bed) - Report Chapter 5
     * Executes inside a single database transaction with pessimistic bed lock.
     */
    @Transactional
    public AllocationDto allocateBed(AllocateBedRequest req, Long actorUserId) {
        Resident resident = residentRepository.findById(req.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));

        if (!"ELIGIBLE".equalsIgnoreCase(resident.getEligibilityStatus())) {
            throw new BusinessException("Resident is not eligible for room allocation (status: " + resident.getEligibilityStatus() + ")");
        }

        if (allocationRepository.existsByResidentIdAndStatus(resident.getId(), "ACTIVE")) {
            throw new BusinessException("Resident already has an active bed allocation. Use transfer instead.", HttpStatus.CONFLICT);
        }

        Bed bed = bedRepository.findByIdForUpdate(req.getBedId())
                .orElseThrow(() -> new ResourceNotFoundException("Bed not found"));

        Room room = bed.getRoom();
        Floor floor = room.getFloor();
        Building building = floor.getBuilding();
        Hostel hostel = building.getHostel();

        if (!"ACTIVE".equalsIgnoreCase(hostel.getStatus())
                || !"ACTIVE".equalsIgnoreCase(building.getStatus())
                || !"ACTIVE".equalsIgnoreCase(floor.getStatus())
                || !"ACTIVE".equalsIgnoreCase(room.getStatus())) {
            throw new BusinessException("Target hostel, building, floor or room is not active");
        }

        if (!"AVAILABLE".equalsIgnoreCase(bed.getStatus()) || allocationRepository.existsByBedIdAndStatus(bed.getId(), "ACTIVE")) {
            throw new BusinessException("Bed is not available for allocation", HttpStatus.CONFLICT);
        }

        RoomAllocation allocation = allocationRepository.save(RoomAllocation.builder()
                .resident(resident)
                .bed(bed)
                .room(room)
                .hostel(hostel)
                .status("ACTIVE")
                .allocatedAt(Instant.now())
                .transferReason(req.getNotes())
                .allocatedBy(actorUserId)
                .build());

        bed.setStatus("OCCUPIED");
        bedRepository.save(bed);

        resident.setAssignedHostelId(hostel.getId());
        residentRepository.save(resident);

        syncHostelCapacity(hostel);
        auditService.logSuccess("HOSTEL", "ALLOCATE_BED", "RoomAllocation", allocation.getId(),
                "{\"residentId\":" + resident.getId() + ",\"bedId\":" + bed.getId() + "}");

        if (resident.getUser() != null) {
            notificationService.sendToUser(resident.getUser().getId(),
                    "Room Allocated",
                    "You have been allocated " + hostel.getName() + " / Room " + room.getRoomNumber() + " / Bed " + bed.getBedNumber(),
                    "HOSTEL", "RoomAllocation", allocation.getId(), actorUserId);
        }

        return toAllocationDto(allocation);
    }

    @Transactional
    public AllocationDto transferBed(TransferBedRequest req, Long actorUserId) {
        Resident resident = residentRepository.findById(req.getResidentId())
                .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));

        RoomAllocation current = allocationRepository.findByResidentIdAndStatus(resident.getId(), "ACTIVE")
                .orElseThrow(() -> new BusinessException("Resident does not have an active allocation to transfer"));

        if (current.getBed().getId().equals(req.getNewBedId())) {
            throw new BusinessException("Target bed must be different from current bed");
        }

        Bed newBed = bedRepository.findByIdForUpdate(req.getNewBedId())
                .orElseThrow(() -> new ResourceNotFoundException("Target bed not found"));

        Room newRoom = newBed.getRoom();
        Hostel newHostel = newRoom.getFloor().getBuilding().getHostel();
        if (!"ACTIVE".equalsIgnoreCase(newRoom.getStatus()) || !"ACTIVE".equalsIgnoreCase(newHostel.getStatus())) {
            throw new BusinessException("Target room or hostel is not active");
        }
        if (!"AVAILABLE".equalsIgnoreCase(newBed.getStatus()) || allocationRepository.existsByBedIdAndStatus(newBed.getId(), "ACTIVE")) {
            throw new BusinessException("Target bed is not available", HttpStatus.CONFLICT);
        }

        Bed oldBed = bedRepository.findByIdForUpdate(current.getBed().getId())
                .orElse(current.getBed());
        current.setStatus("TRANSFERRED");
        current.setVacatedAt(Instant.now());
        current.setTransferReason(req.getReason());
        allocationRepository.save(current);

        oldBed.setStatus("AVAILABLE");
        bedRepository.save(oldBed);

        RoomAllocation nextAlloc = allocationRepository.save(RoomAllocation.builder()
                .resident(resident)
                .bed(newBed)
                .room(newRoom)
                .hostel(newHostel)
                .status("ACTIVE")
                .allocatedAt(Instant.now())
                .transferReason(req.getReason())
                .previousAllocationId(current.getId())
                .allocatedBy(actorUserId)
                .build());

        newBed.setStatus("OCCUPIED");
        bedRepository.save(newBed);

        resident.setAssignedHostelId(newHostel.getId());
        residentRepository.save(resident);

        auditService.logSuccess("HOSTEL", "TRANSFER_BED", "RoomAllocation", nextAlloc.getId(),
                "{\"residentId\":" + resident.getId() + ",\"oldBedId\":" + oldBed.getId() + ",\"newBedId\":" + newBed.getId() + "}");

        if (resident.getUser() != null) {
            notificationService.sendToUser(resident.getUser().getId(),
                    "Room Transferred",
                    "Your accommodation has been transferred to " + newHostel.getName() + " / Room " + newRoom.getRoomNumber() + " / Bed " + newBed.getBedNumber(),
                    "HOSTEL", "RoomAllocation", nextAlloc.getId(), actorUserId);
        }

        return toAllocationDto(nextAlloc);
    }

    @Transactional
    public AllocationDto vacateBed(Long allocationId, String reason, Long actorUserId) {
        RoomAllocation alloc = allocationRepository.findById(allocationId)
                .orElseThrow(() -> new ResourceNotFoundException("Allocation not found"));
        if (!"ACTIVE".equals(alloc.getStatus())) {
            throw new BusinessException("Allocation is not active");
        }
        Bed bed = bedRepository.findByIdForUpdate(alloc.getBed().getId()).orElse(alloc.getBed());
        alloc.setStatus("VACATED");
        alloc.setVacatedAt(Instant.now());
        if (reason != null && !reason.isBlank()) {
            alloc.setTransferReason(reason);
        }
        allocationRepository.save(alloc);

        bed.setStatus("AVAILABLE");
        bedRepository.save(bed);

        auditService.logSuccess("HOSTEL", "VACATE_BED", "RoomAllocation", alloc.getId(),
                "{\"residentId\":" + alloc.getResident().getId() + ",\"bedId\":" + bed.getId() + "}");

        if (alloc.getResident().getUser() != null) {
            notificationService.sendToUser(alloc.getResident().getUser().getId(),
                    "Bed Vacated",
                    "Your bed allocation (" + alloc.getRoom().getRoomNumber() + " / " + bed.getBedNumber() + ") has been vacated.",
                    "HOSTEL", "RoomAllocation", alloc.getId(), actorUserId);
        }

        return toAllocationDto(alloc);
    }

    public Page<AllocationDto> listAllocations(String status, Pageable pageable) {
        Page<RoomAllocation> page = (status != null && !status.isBlank())
                ? allocationRepository.findByStatusOrderByAllocatedAtDesc(status.toUpperCase(), pageable)
                : allocationRepository.findAllByOrderByAllocatedAtDesc(pageable);
        return page.map(this::toAllocationDto);
    }

    public List<AllocationDto> getResidentHistory(Long residentId) {
        return allocationRepository.findByResidentIdOrderByAllocatedAtDesc(residentId).stream()
                .map(this::toAllocationDto).toList();
    }

    private void syncHostelCapacity(Hostel hostel) {
        long count = bedRepository.countByRoomFloorBuildingHostelId(hostel.getId());
        hostel.setTotalCapacity((int) count);
        hostelRepository.save(hostel);
    }

    public HostelSummaryDto toSummary(Hostel h) {
        long total = bedRepository.countByRoomFloorBuildingHostelId(h.getId());
        long occupied = allocationRepository.countByHostelIdAndStatus(h.getId(), "ACTIVE");
        long available = bedRepository.countByRoomFloorBuildingHostelIdAndStatus(h.getId(), "AVAILABLE");
        long maintenance = bedRepository.countByRoomFloorBuildingHostelIdAndStatus(h.getId(), "MAINTENANCE");
        double pct = total > 0 ? Math.round((occupied * 1000.0) / total) / 10.0 : 0.0;
        return HostelSummaryDto.builder()
                .id(h.getId())
                .code(h.getCode())
                .name(h.getName())
                .hostelType(h.getHostelType())
                .address(h.getAddress())
                .wardenUserId(h.getWardenUserId())
                .status(h.getStatus())
                .totalBeds(total)
                .occupiedBeds(occupied)
                .availableBeds(available)
                .maintenanceBeds(maintenance)
                .occupancyPercentage(pct)
                .build();
    }

    private BedDto toBedDto(Bed bed, RoomAllocation activeAlloc) {
        Room r = bed.getRoom();
        Floor f = r.getFloor();
        Building b = f.getBuilding();
        Hostel h = b.getHostel();
        return BedDto.builder()
                .id(bed.getId())
                .roomId(r.getId())
                .roomNumber(r.getRoomNumber())
                .floorId(f.getId())
                .floorName(f.getName())
                .buildingId(b.getId())
                .buildingName(b.getName())
                .hostelId(h.getId())
                .hostelName(h.getName())
                .bedNumber(bed.getBedNumber())
                .status(bed.getStatus())
                .activeResidentId(activeAlloc != null ? activeAlloc.getResident().getId() : null)
                .activeResidentName(activeAlloc != null ? activeAlloc.getResident().getFullName() : null)
                .activeResidentCode(activeAlloc != null ? activeAlloc.getResident().getResidentCode() : null)
                .build();
    }

    public AllocationDto toAllocationDto(RoomAllocation a) {
        return AllocationDto.builder()
                .id(a.getId())
                .residentId(a.getResident().getId())
                .residentCode(a.getResident().getResidentCode())
                .residentName(a.getResident().getFullName())
                .bedId(a.getBed().getId())
                .bedNumber(a.getBed().getBedNumber())
                .roomId(a.getRoom().getId())
                .roomNumber(a.getRoom().getRoomNumber())
                .hostelId(a.getHostel().getId())
                .hostelName(a.getHostel().getName())
                .status(a.getStatus())
                .allocatedAt(a.getAllocatedAt())
                .vacatedAt(a.getVacatedAt())
                .transferReason(a.getTransferReason())
                .previousAllocationId(a.getPreviousAllocationId())
                .build();
    }
}
