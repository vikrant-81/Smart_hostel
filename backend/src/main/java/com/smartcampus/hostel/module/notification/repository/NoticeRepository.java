package com.smartcampus.hostel.module.notification.repository;

import com.smartcampus.hostel.module.notification.entity.Notice;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NoticeRepository extends JpaRepository<Notice, Long> {
    Page<Notice> findByOrderByPinnedDescPublishedAtDesc(Pageable pageable);
}
