package com.smartcampus.hostel.module.notification.repository;

import com.smartcampus.hostel.module.notification.entity.Notification;
import com.smartcampus.hostel.module.notification.entity.NotificationRecipient;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface NotificationRecipientRepository extends JpaRepository<NotificationRecipient, Long> {
    Page<NotificationRecipient> findByUserIdOrderByDeliveredAtDesc(Long userId, Pageable pageable);
    long countByUserIdAndReadFalse(Long userId);
    Optional<NotificationRecipient> findByIdAndUserId(Long id, Long userId);
    List<NotificationRecipient> findByUserIdAndReadFalse(Long userId);
}
