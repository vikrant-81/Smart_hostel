package com.smartcampus.hostel.module.maintenance.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.asset.entity.Asset;
import com.smartcampus.hostel.module.asset.repository.AssetRepository;
import com.smartcampus.hostel.module.asset.service.AssetService;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.complaint.entity.Complaint;
import com.smartcampus.hostel.module.complaint.entity.ComplaintStatusHistory;
import com.smartcampus.hostel.module.complaint.repository.ComplaintRepository;
import com.smartcampus.hostel.module.complaint.repository.ComplaintStatusHistoryRepository;
import com.smartcampus.hostel.module.maintenance.entity.MaintenanceRecord;
import com.smartcampus.hostel.module.maintenance.entity.WorkOrder;
import com.smartcampus.hostel.module.maintenance.repository.MaintenanceRecordRepository;
import com.smartcampus.hostel.module.maintenance.repository.WorkOrderRepository;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OperationsService {

    private final ComplaintRepository complaintRepository;
    private final ComplaintStatusHistoryRepository historyRepository;
    private final WorkOrderRepository workOrderRepository;
    private final MaintenanceRecordRepository maintenanceRecordRepository;
    private final ResidentRepository residentRepository;
    private final AssetRepository assetRepository;
    private final AssetService assetService;
    private final SystemSettingService settingService;
    private final NotificationService notificationService;
    private final AuditService auditService;

    // COMPLAINTS
    public Page<Complaint> listComplaints(String status, CustomUserDetails actor, Pageable pageable) {
        if (actor.hasRole("RESIDENT") && !actor.hasPermission("COMPLAINT:MANAGE")) {
            Resident self = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
            return complaintRepository.findByResidentIdOrderByCreatedAtDesc(self.getId(), pageable);
        }
        if (status != null && !status.isBlank()) {
            return complaintRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase(), pageable);
        }
        return complaintRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional
    public Complaint createComplaint(Long userId, Long roomId, String category, String priority, String title, String description) {
        Resident resident = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        String ticket = "CMP-" + (System.currentTimeMillis() % 1000000);
        Complaint c = complaintRepository.save(Complaint.builder()
                .ticketNumber(ticket)
                .resident(resident)
                .roomId(roomId)
                .category(category.toUpperCase())
                .priority(priority != null ? priority.toUpperCase() : "MEDIUM")
                .title(title.trim())
                .description(description.trim())
                .status("OPEN")
                .build());
        recordHistory(c, null, "OPEN", userId, "Complaint submitted");
        auditService.logSuccess("COMPLAINT", "CREATE_COMPLAINT", "Complaint", c.getId(), "{\"ticket\":\"" + ticket + "\"}");
        return c;
    }

    @Transactional
    public Complaint assignComplaint(Long id, Long staffUserId, String comment, Long actorId) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
        String prev = c.getStatus();
        c.setAssignedToUserId(staffUserId);
        c.setStatus("ASSIGNED");
        Complaint saved = complaintRepository.save(c);
        recordHistory(saved, prev, "ASSIGNED", actorId, comment != null ? comment : "Assigned to staff #" + staffUserId);
        notifyResident(saved, "Complaint Assigned", "Your complaint " + saved.getTicketNumber() + " has been assigned.");
        return saved;
    }

    @Transactional
    public Complaint updateComplaintStatus(Long id, String nextStatus, String resolutionNotes, Long actorId) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
        String prev = c.getStatus();
        String target = nextStatus.toUpperCase();

        switch (target) {
            case "IN_PROGRESS", "RESOLVED", "CLOSED" -> {
                c.setStatus(target);
                if ("RESOLVED".equals(target)) {
                    c.setResolvedAt(Instant.now());
                    c.setResolutionNotes(resolutionNotes);
                } else if ("CLOSED".equals(target)) {
                    c.setClosedAt(Instant.now());
                    if (resolutionNotes != null) c.setResolutionNotes(resolutionNotes);
                }
            }
            default -> throw new BusinessException("Invalid complaint status transition: " + target);
        }
        Complaint saved = complaintRepository.save(c);
        recordHistory(saved, prev, target, actorId, resolutionNotes);
        auditService.logSuccess("COMPLAINT", "STATUS_CHANGE", "Complaint", saved.getId(),
                "{\"from\":\"" + prev + "\",\"to\":\"" + target + "\"}");
        notifyResident(saved, "Complaint " + target, "Complaint " + saved.getTicketNumber() + " is now " + target + ".");
        return saved;
    }

    @Transactional
    public Complaint reopenComplaint(Long id, String comment, Long userId) {
        if (!settingService.getBoolean("complaint.allow_reopen", true)) {
            throw new BusinessException("Reopening complaints is disabled by institutional policy");
        }
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
        if (c.getResident().getUser() == null || !c.getResident().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Only the requester can reopen this complaint");
        }
        if (!List.of("RESOLVED", "CLOSED").contains(c.getStatus())) {
            throw new BusinessException("Only RESOLVED or CLOSED complaints can be reopened");
        }
        String prev = c.getStatus();
        c.setStatus("REOPENED");
        Complaint saved = complaintRepository.save(c);
        recordHistory(saved, prev, "REOPENED", userId, comment);
        return saved;
    }

    @Transactional
    public Complaint submitFeedback(Long id, int rating, String comment, Long userId) {
        Complaint c = complaintRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Complaint not found"));
        if (c.getResident().getUser() == null || !c.getResident().getUser().getId().equals(userId)) {
            throw new AccessDeniedException("Only the requester can submit feedback");
        }
        c.setFeedbackRating(rating);
        c.setFeedbackComment(comment);
        return complaintRepository.save(c);
    }

    public List<ComplaintStatusHistory> getComplaintHistory(Long complaintId) {
        return historyRepository.findByComplaintIdOrderByChangedAtAsc(complaintId);
    }

    // WORK ORDERS & MAINTENANCE
    public Page<WorkOrder> listWorkOrders(String status, CustomUserDetails actor, Pageable pageable) {
        if (actor.hasRole("MAINTENANCE_STAFF") && !actor.hasPermission("WORK_ORDER:MANAGE")) {
            return workOrderRepository.findByAssignedToUserIdOrderByCreatedAtDesc(actor.getId(), pageable);
        }
        if (status != null && !status.isBlank()) {
            return workOrderRepository.findByStatusOrderByCreatedAtDesc(status.toUpperCase(), pageable);
        }
        return workOrderRepository.findAllByOrderByCreatedAtDesc(pageable);
    }

    @Transactional
    public WorkOrder createWorkOrder(Long complaintId, Long roomId, Long assetId, Long hostelId,
                                     String workType, String priority, String title, String issueDescription,
                                     Long assignedToUserId, LocalDate scheduledDate, Long actorId) {
        String woNum = "WO-" + (System.currentTimeMillis() % 1000000);
        String initialStatus = assignedToUserId != null ? "ASSIGNED" : "OPEN";

        if (assetId != null) {
            Asset asset = assetRepository.findById(assetId)
                    .orElseThrow(() -> new ResourceNotFoundException("Linked asset not found"));
            asset.setLifecycleStatus("UNDER_MAINTENANCE");
            assetRepository.save(asset);
        }

        WorkOrder wo = workOrderRepository.save(WorkOrder.builder()
                .workOrderNumber(woNum)
                .complaintId(complaintId)
                .roomId(roomId)
                .assetId(assetId)
                .hostelId(hostelId)
                .workType(workType != null ? workType.toUpperCase() : "CORRECTIVE")
                .priority(priority != null ? priority.toUpperCase() : "MEDIUM")
                .title(title.trim())
                .issueDescription(issueDescription.trim())
                .assignedToUserId(assignedToUserId)
                .status(initialStatus)
                .scheduledDate(scheduledDate)
                .createdBy(actorId)
                .build());

        if (complaintId != null) {
            complaintRepository.findById(complaintId).ifPresent(c -> {
                if ("OPEN".equals(c.getStatus()) || "REOPENED".equals(c.getStatus())) {
                    String prev = c.getStatus();
                    c.setStatus("ASSIGNED");
                    if (assignedToUserId != null) c.setAssignedToUserId(assignedToUserId);
                    complaintRepository.save(c);
                    recordHistory(c, prev, "ASSIGNED", actorId, "Linked to Work Order " + woNum);
                }
            });
        }

        if (assignedToUserId != null) {
            notificationService.sendToUser(assignedToUserId,
                    "New Work Order Assigned",
                    "Work Order " + woNum + ": " + title,
                    "MAINTENANCE", "WorkOrder", wo.getId(), actorId);
        }
        auditService.logSuccess("MAINTENANCE", "CREATE_WORK_ORDER", "WorkOrder", wo.getId(), "{\"number\":\"" + woNum + "\"}");
        return wo;
    }

    @Transactional
    public WorkOrder updateWorkOrderProgress(Long id, String status, String partsUsed, BigDecimal costAmount,
                                             String completionNotes, Long actorId) {
        WorkOrder wo = workOrderRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Work order not found"));
        String target = status.toUpperCase();
        wo.setStatus(target);
        if ("IN_PROGRESS".equals(target) && wo.getStartedAt() == null) {
            wo.setStartedAt(Instant.now());
        }
        if (partsUsed != null) wo.setPartsUsed(partsUsed);
        if (costAmount != null) wo.setCostAmount(costAmount);
        if (completionNotes != null) wo.setCompletionNotes(completionNotes);

        if ("COMPLETED".equals(target)) {
            if (wo.getCompletionNotes() == null || wo.getCompletionNotes().isBlank()) {
                throw new BusinessException("Completion notes are required when closing a work order");
            }
            wo.setCompletedAt(Instant.now());
            maintenanceRecordRepository.save(MaintenanceRecord.builder()
                    .workOrderId(wo.getId())
                    .roomId(wo.getRoomId())
                    .assetId(wo.getAssetId())
                    .performedBy(actorId)
                    .summary(wo.getCompletionNotes())
                    .partsCost(wo.getCostAmount())
                    .performedAt(Instant.now())
                    .build());

            if (wo.getAssetId() != null) {
                assetService.recordMaintenance(wo.getAssetId(), wo.getId(), LocalDate.now(),
                        wo.getCompletionNotes(), wo.getCostAmount(), "AVAILABLE", null, actorId);
            }
            if (wo.getComplaintId() != null) {
                complaintRepository.findById(wo.getComplaintId()).ifPresent(c -> {
                    if (!List.of("RESOLVED", "CLOSED").contains(c.getStatus())) {
                        String prev = c.getStatus();
                        c.setStatus("RESOLVED");
                        c.setResolvedAt(Instant.now());
                        c.setResolutionNotes("Resolved via Work Order " + wo.getWorkOrderNumber() + ": " + wo.getCompletionNotes());
                        complaintRepository.save(c);
                        recordHistory(c, prev, "RESOLVED", actorId, c.getResolutionNotes());
                        notifyResident(c, "Complaint Resolved", "Your complaint " + c.getTicketNumber() + " has been resolved.");
                    }
                });
            }
        }

        WorkOrder saved = workOrderRepository.save(wo);
        auditService.logSuccess("MAINTENANCE", "UPDATE_WORK_ORDER", "WorkOrder", saved.getId(), "{\"status\":\"" + target + "\"}");
        return saved;
    }

    public List<MaintenanceRecord> listMaintenanceRecords() {
        return maintenanceRecordRepository.findTop50ByOrderByPerformedAtDesc();
    }

    private void recordHistory(Complaint c, String from, String to, Long actorId, String comment) {
        historyRepository.save(ComplaintStatusHistory.builder()
                .complaint(c)
                .fromStatus(from)
                .toStatus(to)
                .changedBy(actorId)
                .comment(comment)
                .changedAt(Instant.now())
                .build());
    }

    private void notifyResident(Complaint c, String title, String msg) {
        if (c.getResident().getUser() != null) {
            notificationService.sendToUser(c.getResident().getUser().getId(), title, msg, "COMPLAINT", "Complaint", c.getId(), null);
        }
    }
}
