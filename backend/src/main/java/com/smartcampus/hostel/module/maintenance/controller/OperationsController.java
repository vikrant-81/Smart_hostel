package com.smartcampus.hostel.module.maintenance.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.complaint.entity.Complaint;
import com.smartcampus.hostel.module.complaint.entity.ComplaintStatusHistory;
import com.smartcampus.hostel.module.maintenance.entity.MaintenanceRecord;
import com.smartcampus.hostel.module.maintenance.entity.WorkOrder;
import com.smartcampus.hostel.module.maintenance.service.OperationsService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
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
public class OperationsController {

    private final OperationsService operationsService;

    @GetMapping("/api/complaints")
    @PreAuthorize("hasAnyAuthority('COMPLAINT:MANAGE','COMPLAINT:CREATE')")
    public ApiResponse<PageResponse<Complaint>> listComplaints(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(PageResponse.from(
                operationsService.listComplaints(status, user, PageRequest.of(page, size))));
    }

    @PostMapping("/api/complaints")
    @PreAuthorize("hasAuthority('COMPLAINT:CREATE')")
    public ApiResponse<Complaint> createComplaint(@Valid @RequestBody CreateComplaintReq req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Complaint registered", operationsService.createComplaint(
                user.getId(), req.roomId, req.category, req.priority, req.title, req.description));
    }

    @PostMapping("/api/complaints/{id}/assign")
    @PreAuthorize("hasAuthority('COMPLAINT:MANAGE')")
    public ApiResponse<Complaint> assignComplaint(@PathVariable Long id,
                                                    @Valid @RequestBody AssignReq req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Complaint assigned", operationsService.assignComplaint(id, req.staffUserId, req.comment, user.getId()));
    }

    @PatchMapping("/api/complaints/{id}/status")
    @PreAuthorize("hasAuthority('COMPLAINT:MANAGE')")
    public ApiResponse<Complaint> updateComplaintStatus(@PathVariable Long id,
                                                          @Valid @RequestBody ComplaintStatusReq req,
                                                          @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Complaint status updated", operationsService.updateComplaintStatus(id, req.status, req.resolutionNotes, user.getId()));
    }

    @PostMapping("/api/complaints/{id}/reopen")
    @PreAuthorize("hasAuthority('COMPLAINT:CREATE')")
    public ApiResponse<Complaint> reopen(@PathVariable Long id,
                                         @RequestBody(required = false) ReopenReq req,
                                         @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Complaint reopened", operationsService.reopenComplaint(id, req != null ? req.comment : "Issue persists", user.getId()));
    }

    @PostMapping("/api/complaints/{id}/feedback")
    @PreAuthorize("hasAuthority('COMPLAINT:CREATE')")
    public ApiResponse<Complaint> feedback(@PathVariable Long id,
                                           @Valid @RequestBody FeedbackReq req,
                                           @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Feedback saved", operationsService.submitFeedback(id, req.rating, req.comment, user.getId()));
    }

    @GetMapping("/api/complaints/{id}/history")
    @PreAuthorize("hasAnyAuthority('COMPLAINT:MANAGE','COMPLAINT:CREATE')")
    public ApiResponse<List<ComplaintStatusHistory>> history(@PathVariable Long id) {
        return ApiResponse.ok(operationsService.getComplaintHistory(id));
    }

    // WORK ORDERS
    @GetMapping("/api/work-orders")
    @PreAuthorize("hasAnyAuthority('WORK_ORDER:MANAGE','WORK_ORDER:EXECUTE')")
    public ApiResponse<PageResponse<WorkOrder>> listWorkOrders(
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(PageResponse.from(
                operationsService.listWorkOrders(status, user, PageRequest.of(page, size))));
    }

    @PostMapping("/api/work-orders")
    @PreAuthorize("hasAuthority('WORK_ORDER:MANAGE')")
    public ApiResponse<WorkOrder> createWorkOrder(@Valid @RequestBody CreateWorkOrderReq req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Work order created", operationsService.createWorkOrder(
                req.complaintId, req.roomId, req.assetId, req.hostelId, req.workType,
                req.priority, req.title, req.issueDescription, req.assignedToUserId, req.scheduledDate, user.getId()));
    }

    @PatchMapping("/api/work-orders/{id}/progress")
    @PreAuthorize("hasAnyAuthority('WORK_ORDER:EXECUTE','WORK_ORDER:MANAGE')")
    public ApiResponse<WorkOrder> updateWorkOrder(@PathVariable Long id,
                                                    @Valid @RequestBody WorkOrderProgressReq req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Work order updated", operationsService.updateWorkOrderProgress(
                id, req.status, req.partsUsed, req.costAmount, req.completionNotes, user.getId()));
    }

    @GetMapping("/api/work-orders/history")
    @PreAuthorize("hasAnyAuthority('WORK_ORDER:MANAGE','WORK_ORDER:EXECUTE')")
    public ApiResponse<List<MaintenanceRecord>> maintenanceHistory() {
        return ApiResponse.ok(operationsService.listMaintenanceRecords());
    }

    @Data public static class CreateComplaintReq { Long roomId; @NotBlank String category; String priority; @NotBlank String title; @NotBlank String description; }
    @Data public static class AssignReq { @NotNull Long staffUserId; String comment; }
    @Data public static class ComplaintStatusReq { @NotBlank String status; String resolutionNotes; }
    @Data public static class ReopenReq { String comment; }
    @Data public static class FeedbackReq { @Min(1) @Max(5) int rating; String comment; }
    @Data public static class CreateWorkOrderReq { Long complaintId; Long roomId; Long assetId; Long hostelId; String workType; String priority; @NotBlank String title; @NotBlank String issueDescription; Long assignedToUserId; LocalDate scheduledDate; }
    @Data public static class WorkOrderProgressReq { @NotBlank String status; String partsUsed; BigDecimal costAmount; String completionNotes; }
}
