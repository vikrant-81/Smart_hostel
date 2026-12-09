package com.smartcampus.hostel.module.mess.repository;

import com.smartcampus.hostel.module.mess.entity.Menu;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface MenuRepository extends JpaRepository<Menu, Long> {
    List<Menu> findByMenuDateOrderByIdDesc(LocalDate date);
    List<Menu> findByMenuDateBetweenOrderByMenuDateAsc(LocalDate start, LocalDate end);
}
