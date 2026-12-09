package com.smartcampus.hostel.module.mess.controller;

import com.smartcampus.hostel.common.ApiResponse;
import com.smartcampus.hostel.module.mess.dto.MessDtos.*;
import com.smartcampus.hostel.module.mess.entity.MealCount;
import com.smartcampus.hostel.module.mess.entity.MealPreference;
import com.smartcampus.hostel.module.mess.service.MessService;
import com.smartcampus.hostel.module.resident.service.ResidentService;
import com.smartcampus.hostel.security.CustomUserDetails;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class MessController {

    private final MessService messService;
    private final ResidentService residentService;

    @GetMapping("/api/menus")
    @PreAuthorize("hasAnyAuthority('MESS:VIEW','MESS:SELECT','MESS:MANAGE')")
    public ApiResponse<List<MenuDto>> listMenus(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(messService.getMenus(start, end, user));
    }

    @PostMapping("/api/menus")
    @PreAuthorize("hasAuthority('MESS:MANAGE')")
    public ApiResponse<MenuDto> createMenu(@Valid @RequestBody CreateMenuRequest req,
                                           @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Menu published", messService.createMenu(req, user.getId()));
    }

    @GetMapping("/api/meals")
    @PreAuthorize("hasAnyAuthority('MESS:VIEW','MESS:SELECT','MESS:MANAGE')")
    public ApiResponse<List<MealDto>> listMeals(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(messService.getMealsByDate(date, user));
    }

    @PostMapping("/api/meals")
    @PreAuthorize("hasAuthority('MESS:MANAGE')")
    public ApiResponse<MealDto> createMeal(@Valid @RequestBody CreateMealRequest req) {
        return ApiResponse.ok("Meal added", messService.createMeal(req));
    }

    @PutMapping("/api/meals/{id}/quantities")
    @PreAuthorize("hasAuthority('MESS:MANAGE')")
    public ApiResponse<MealCount> updateQuantities(@PathVariable Long id,
                                                   @Valid @RequestBody UpdateMealCountQuantitiesRequest req,
                                                   @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Meal quantities updated", messService.updateQuantities(id, req, user.getId()));
    }

    @PostMapping("/api/meal-selections")
    @PreAuthorize("hasAnyAuthority('MESS:SELECT','MESS:MANAGE')")
    public ApiResponse<MealSelectionDto> selectMeal(@Valid @RequestBody MealSelectionRequest req,
                                                    @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Meal selection saved", messService.selectMeal(req, user));
    }

    @GetMapping("/api/meal-selections")
    @PreAuthorize("hasAnyAuthority('MESS:VIEW','MESS:SELECT','MESS:MANAGE')")
    public ApiResponse<List<MealSelectionDto>> listSelections(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @AuthenticationPrincipal CustomUserDetails user) {
        if (user.hasRole("RESIDENT") && !user.hasPermission("MESS:MANAGE")) {
            Long resId = residentService.requireResidentByUserId(user.getId()).getId();
            return ApiResponse.ok(messService.getResidentSelections(resId));
        }
        return ApiResponse.ok(messService.getSelectionsByDate(date));
    }

    @GetMapping("/api/meal-selections/preference")
    @PreAuthorize("hasAuthority('MESS:SELECT')")
    public ApiResponse<MealPreference> getPreference(@AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok(messService.getPreference(user.getId()));
    }

    @PutMapping("/api/meal-selections/preference")
    @PreAuthorize("hasAuthority('MESS:SELECT')")
    public ApiResponse<MealPreference> updatePreference(@Valid @RequestBody UpdatePreferenceRequest req,
                                                        @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Meal preference saved", messService.updatePreference(user.getId(), req));
    }

    @GetMapping("/api/mess-wastage")
    @PreAuthorize("hasAnyAuthority('MESS:VIEW','MESS:MANAGE')")
    public ApiResponse<List<WastageDto>> listWastage(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate start,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate end) {
        return ApiResponse.ok(messService.listWastage(start, end));
    }

    @PostMapping("/api/mess-wastage")
    @PreAuthorize("hasAuthority('MESS:MANAGE')")
    public ApiResponse<WastageDto> recordWastage(@Valid @RequestBody CreateWastageRequest req,
                                                 @AuthenticationPrincipal CustomUserDetails user) {
        return ApiResponse.ok("Wastage recorded", messService.recordWastage(req, user.getId()));
    }
}
