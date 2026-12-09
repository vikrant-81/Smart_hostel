package com.smartcampus.hostel.module.hostel.repository;

import com.smartcampus.hostel.module.hostel.entity.Room;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RoomRepository extends JpaRepository<Room, Long> {
    List<Room> findByFloorIdOrderByRoomNumberAsc(Long floorId);
    List<Room> findByFloorBuildingHostelId(Long hostelId);
}
