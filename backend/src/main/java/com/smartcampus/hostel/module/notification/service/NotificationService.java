package com.smartcampus.hostel.module.notification.service;

import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.auth.entity.User;
import com.smartcampus.hostel.module.auth.repository.UserRepository;
import com.smartcampus.hostel.module.notification.entity.Notice;
import com.smartcampus.hostel.module.notification.entity.Notification;
import com.smartcampus.hostel.module.notification.entity.NotificationRecipient;
import com.smartcampus.hostel.module.notification.repository.NoticeRepository;
import com.smartcampus.hostel.module.notification.repository.NotificationRecipientRepository;
import com.smartcampus.hostel.module.notification.repository.NotificationRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@RequiredArgsConstructor
public class NotificationService {

    private final NoticeRepository noticeRepository;
    private final NotificationRepository notificationRepository;
    private final NotificationRecipientRepository recipientRepository;
    private final UserRepository userRepository;
    private final AuditService auditService;

    @Transactional
    public void sendToUser(Long userId, String title, String message, String category, String refType, Long refId, Long createdBy) {
        if (userId == null) return;
        Notification notif = notificationRepository.save(Notification.builder()
                .title(title)
                .message(message)
                .category(category)
                .referenceType(refType)
                .referenceId(refId)
                .createdBy(createdBy)
                .build());
        recipientRepository.save(NotificationRecipient.builder()
                .notification(notif)
                .userId(userId)
                .build());
    }

    @Transactional
    public void broadcastToUsers(List<Long> userIds, String title, String message, String category, String refType, Long refId, Long createdBy) {
        if (userIds == null || userIds.isEmpty()) return;
        Notification notif = notificationRepository.save(Notification.builder()
                .title(title)
                .message(message)
                .category(category)
                .referenceType(refType)
                .referenceId(refId)
                .createdBy(createdBy)
                .build());
        for (Long uid : userIds) {
            recipientRepository.save(NotificationRecipient.builder()
                    .notification(notif)
                    .userId(uid)
                    .build());
        }
    }

    public Page<NotificationRecipient> getUserNotifications(Long userId, Pageable pageable) {
        return recipientRepository.findByUserIdOrderByDeliveredAtDesc(userId, pageable);
    }

    public long unreadCount(Long userId) {
        return recipientRepository.countByUserIdAndReadFalse(userId);
    }

    @Transactional
    public NotificationRecipient markRead(Long recipientId, Long userId) {
        NotificationRecipient nr = recipientRepository.findByIdAndUserId(recipientId, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Notification not found"));
        nr.setRead(true);
        nr.setReadAt(Instant.now());
        return recipientRepository.save(nr);
    }

    @Transactional
    public void markAllRead(Long userId) {
        List<NotificationRecipient> unread = recipientRepository.findByUserIdAndReadFalse(userId);
        Instant now = Instant.now();
        unread.forEach(n -> {
            n.setRead(true);
            n.setReadAt(now);
        });
        recipientRepository.saveAll(unread);
    }

    public Page<Notice> listNotices(Pageable pageable) {
        return noticeRepository.findByOrderByPinnedDescPublishedAtDesc(pageable);
    }

    @Transactional
    public Notice publishNotice(String title, String content, String category, String targetRole, Long targetHostelId, boolean pinned, Long publisherId) {
        Notice notice = noticeRepository.save(Notice.builder()
                .title(title)
                .content(content)
                .category(category)
                .targetRole(targetRole)
                .targetHostelId(targetHostelId)
                .pinned(pinned)
                .publishedBy(publisherId)
                .publishedAt(Instant.now())
                .build());

        List<Long> targetUserIds = userRepository.findAll().stream()
                .filter(u -> "ACTIVE".equalsIgnoreCase(u.getStatus()))
                .filter(u -> targetRole == null || targetRole.isBlank() ||
                        u.getRoles().stream().anyMatch(r -> r.getCode().equalsIgnoreCase(targetRole)))
                .map(User::getId)
                .toList();

        broadcastToUsers(targetUserIds, "Notice: " + title,
                content.length() > 250 ? content.substring(0, 247) + "..." : content,
                category, "Notice", notice.getId(), publisherId);

        auditService.logSuccess("NOTIFICATION", "PUBLISH_NOTICE", "Notice", notice.getId(),
                "{\"title\":\"" + title + "\",\"category\":\"" + category + "\"}");
        return notice;
    }

    @Transactional
    public void deleteNotice(Long id) {
        if (!noticeRepository.existsById(id)) {
            throw new ResourceNotFoundException("Notice not found");
        }
        noticeRepository.deleteById(id);
    }
}
