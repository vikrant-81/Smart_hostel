package com.smartcampus.hostel.module.resident.repository;

import com.smartcampus.hostel.module.resident.entity.Attendance;
import com.smartcampus.hostel.module.resident.entity.LeaveRequest;
import com.smartcampus.hostel.module.resident.entity.Outpass;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface AttendanceRepository extends JpaRepository<Attendance, Long> {
    Optional<Attendance> findByResidentIdAndAttendanceDate(Long residentId, LocalDate date);
    Page<Attendance> findByResidentIdOrderByAttendanceDateDesc(Long residentId, Pageable pageable);
    List<Attendance> findByAttendanceDate(LocalDate date);
    long countByAttendanceDateAndStatus(LocalDate date, String status);
}
