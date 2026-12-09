package com.smartcampus.hostel.module.hostel.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.hostel.dto.HostelDtos.*;
import com.smartcampus.hostel.module.hostel.entity.*;
import com.smartcampus.hostel.module.hostel.service.HostelService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class HostelController {

    private final HostelService hostelService;

    @GetMapping("/api/hostels")
    @PreAuthorize("hasAnyAuthority('HOSTEL:VIEW','HOSTEL:MANAGE')")
    public ApiResponse<List<HostelSummaryDto>> listHostels() {
        return ApiResponse.ok(hostelService.listHostels());
    }

    @PostMapping("/api/hostels")
    @PreAuthorize("hasAuthority('HOSTEL:MANAGE')")
    public ApiResponse<HostelSummaryDto> createHostel(@Valid @RequestBody CreateHostelRequest req) {
        return ApiResponse.ok("Hostel created", hostelService.createHostel(req));
    }

    @GetMapping("/api/hostels/{id}/map")
    @PreAuthorize("hasAnyAuthority('HOSTEL:VIEW','HOSTEL:MANAGE')")
    public ApiResponse<HostelMapDto> getHostelMap(@PathVariable Long id) {
        return ApiResponse.ok(hostelService.getHostelMap(id));
    }

    @PostMapping("/api/hostels/buildings")
    @PreAuthorize("hasAuthority('HOSTEL:MANAGE')")
    public ApiResponse<Building> createBuilding(@Valid @RequestBody CreateBuildingRequest req) {
        return ApiResponse.ok("Building created", hostelService.createBuilding(req));
    }

    @PostMapping("/api/hostels/floors")
    @PreAuthorize("hasAuthority('HOSTEL:MANAGE')")
    public ApiResponse<Floor> createFloor(@Valid @RequestBody CreateFloorRequest req) {
        return ApiResponse.ok("Floor created", hostelService.createFloor(req));
    }

    @PostMapping("/api/rooms")
    @PreAuthorize("hasAuthority('HOSTEL:MANAGE')")
    public ApiResponse<Room> createRoom(@Valid @RequestBody CreateRoomRequest req) {
        return ApiResponse.ok("Room created", hostelService.createRoom(req));
    }

    @PostMapping("/api/beds")
    @PreAuthorize("hasAuthority('HOSTEL:MANAGE')")
    public ApiResponse<Bed> createBed(@Valid @RequestBody CreateBedRequest req) {
        return ApiResponse.ok("Bed created", hostelService.createBed(req));
    }

    @GetMapping("/api/beds/available")
    @PreAuthorize("hasAnyAuthority('HOSTEL:VIEW','HOSTEL:MANAGE','ALLOCATION:MANAGE')")
    public ApiResponse<List<BedDto>> listAvailableBeds(@RequestParam(required = false) Long hostelId) {
        return ApiResponse.ok(hostelService.listAvailableBeds(hostelId));
    }

    @PatchMapping("/api/beds/{id}/status")
    @PreAuthorize("hasAuthority('HOSTEL:MANAGE')")
    public ApiResponse<Bed> updateBedStatus(@PathVariable Long id, @RequestBody Map<String, String> body) {
        return ApiResponse.ok("Bed status updated", hostelService.updateBedStatus(id, body.get("status")));
    }

    @GetMapping("/api/allocations")
    @PreAuthorize("hasAnyAuthority('ALLOCATION:MANAGE','HOSTEL:VIEW')")
    public ApiResponse<PageResponse<AllocationDto>> listAllocations(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.from(
                hostelService.listAllocations(status, PageRequest.of(page, size))));
    }

    @PostMapping("/api/allocations")
    @PreAuthorize("hasAuthority('ALLOCATION:MANAGE')")
    public ApiResponse<AllocationDto> allocate(@Valid @RequestBody AllocateBedRequest req,
                                               @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Bed allocated successfully", hostelService.allocateBed(req, user.getId()));
    }

    @PostMapping("/api/allocations/transfer")
    @PreAuthorize("hasAuthority('ALLOCATION:MANAGE')")
    public ApiResponse<AllocationDto> transfer(@Valid @RequestBody TransferBedRequest req,
                                               @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Resident transferred successfully", hostelService.transferBed(req, user.getId()));
    }

    @PostMapping("/api/allocations/{id}/vacate")
    @PreAuthorize("hasAuthority('ALLOCATION:MANAGE')")
    public ApiResponse<AllocationDto> vacate(@PathVariable Long id,
                                             @RequestBody(required = false) VacateBedRequest req,
                                             @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Bed vacated", hostelService.vacateBed(id, req != null ? req.getReason() : null, user.getId()));
    }
}
