package com.smartcampus.hostel.module.notification.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.common.PageResponse;
import com.smartcampus.hostel.module.notification.entity.Notice;
import com.smartcampus.hostel.module.notification.entity.NotificationRecipient;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import lombok.Builder;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.Map;

@RestController
@RequiredArgsConstructor
public class NotificationController {

    private final NotificationService notificationService;

    @GetMapping("/api/notifications")
    public ApiResponse<PageResponse<NotificationItemDto>> myNotifications(
            @AuthenticationPrincipal CustomUserDetails user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.from(
                notificationService.getUserNotifications(user.getId(), PageRequest.of(page, size))
                        .map(this::toDto)));
    }

    @GetMapping("/api/notifications/unread-count")
    public ApiResponse<Map<String, Long>> unreadCount(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(Map.of("unreadCount", notificationService.unreadCount(user.getId())));
    }

    @PatchMapping("/api/notifications/{id}/read")
    public ApiResponse<NotificationItemDto> markRead(@PathVariable Long id,
                                                     @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(toDto(notificationService.markRead(id, user.getId())));
    }

    @PostMapping("/api/notifications/read-all")
    public ApiResponse<Void> markAllRead(@AuthenticationPrincipal CustomUserDetails user) {
        notificationService.markAllRead(user.getId());
        return ApiResponse.ok("All notifications marked as read", null);
    }

    @GetMapping("/api/notices")
    public ApiResponse<PageResponse<NoticeDto>> listNotices(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return ApiResponse.ok(PageResponse.from(
                notificationService.listNotices(PageRequest.of(page, size)).map(this::toNoticeDto)));
    }

    @PostMapping("/api/notices")
    @PreAuthorize("hasAuthority('NOTICE:PUBLISH')")
    public ApiResponse<NoticeDto> publishNotice(@Valid @RequestBody CreateNoticeRequest req,
                                                @AuthenticationPrincipal CustomUserDetails user) {
        Notice n = notificationService.publishNotice(
                req.getTitle(), req.getContent(), req.getCategory(),
                req.getTargetRole(), req.getTargetHostelId(), req.isPinned(), user.getId());
        return ApiResponse.ok("Notice published", toNoticeDto(n));
    }

    @DeleteMapping("/api/notices/{id}")
    @PreAuthorize("hasAuthority('NOTICE:PUBLISH')")
    public ApiResponse<Void> deleteNotice(@PathVariable Long id) {
        notificationService.deleteNotice(id);
        return ApiResponse.ok("Notice removed", null);
    }

    private NotificationItemDto toDto(NotificationRecipient nr) {
        return NotificationItemDto.builder()
                .id(nr.getId())
                .notificationId(nr.getNotification().getId())
                .title(nr.getNotification().getTitle())
                .message(nr.getNotification().getMessage())
                .category(nr.getNotification().getCategory())
                .referenceType(nr.getNotification().getReferenceType())
                .referenceId(nr.getNotification().getReferenceId())
                .read(nr.isRead())
                .readAt(nr.getReadAt())
                .deliveredAt(nr.getDeliveredAt())
                .build();
    }

    private NoticeDto toNoticeDto(Notice n) {
        return NoticeDto.builder()
                .id(n.getId())
                .title(n.getTitle())
                .content(n.getContent())
                .category(n.getCategory())
                .targetRole(n.getTargetRole())
                .targetHostelId(n.getTargetHostelId())
                .pinned(n.isPinned())
                .publishedBy(n.getPublishedBy())
                .publishedAt(n.getPublishedAt())
                .build();
    }

    @Data
    public static class CreateNoticeRequest {
        @NotBlank private String title;
        @NotBlank private String content;
        @NotBlank private String category;
        private String targetRole;
        private Long targetHostelId;
        private boolean pinned;
    }

    @Data
    @Builder
    public static class NotificationItemDto {
        private Long id;
        private Long notificationId;
        private String title;
        private String message;
        private String category;
        private String referenceType;
        private Long referenceId;
        private boolean read;
        private Instant readAt;
        private Instant deliveredAt;
    }

    @Data
    @Builder
    public static class NoticeDto {
        private Long id;
        private String title;
        private String content;
        private String category;
        private String targetRole;
        private Long targetHostelId;
        private boolean pinned;
        private Long publishedBy;
        private Instant publishedAt;
    }
}
