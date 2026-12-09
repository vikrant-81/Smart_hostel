package com.smartcampus.hostel.module.notification.repository;

import com.smartcampus.hostel.module.notification.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
}
