package com.smartcampus.hostel.module.mess.service;

import com.smartcampus.hostel.common.BusinessException;
import com.smartcampus.hostel.common.ResourceNotFoundException;
import com.smartcampus.hostel.module.audit.service.AuditService;
import com.smartcampus.hostel.module.mess.dto.MessDtos.*;
import com.smartcampus.hostel.module.mess.entity.*;
import com.smartcampus.hostel.module.mess.repository.*;
import com.smartcampus.hostel.module.resident.entity.Resident;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import com.smartcampus.hostel.module.settings.service.SystemSettingService;
import com.smartcampus.hostel.security.CustomUserDetails;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class MessService {

    private final MenuRepository menuRepository;
    private final MealRepository mealRepository;
    private final MealPreferenceRepository preferenceRepository;
    private final MealSelectionRepository selectionRepository;
    private final MealCountRepository mealCountRepository;
    private final WastageRecordRepository wastageRepository;
    private final ResidentRepository residentRepository;
    private final SystemSettingService settingService;
    private final AuditService auditService;

    @Transactional
    public MenuDto createMenu(CreateMenuRequest req, Long actorId) {
        Menu menu = menuRepository.save(Menu.builder()
                .menuDate(req.getMenuDate())
                .hostelId(req.getHostelId())
                .title(req.getTitle().trim())
                .holidayFlag(req.isHolidayFlag())
                .holidayNote(req.getHolidayNote())
                .published(req.isPublished())
                .createdBy(actorId)
                .build());
        auditService.logSuccess("MESS", "CREATE_MENU", "Menu", menu.getId(), "{\"date\":\"" + menu.getMenuDate() + "\"}");
        return toMenuDto(menu, null);
    }

    @Transactional
    public MealDto createMeal(CreateMealRequest req) {
        Menu menu = menuRepository.findById(req.getMenuId())
                .orElseThrow(() -> new ResourceNotFoundException("Menu not found"));
        String mealType = req.getMealType().toUpperCase();
        if (!List.of("BREAKFAST", "LUNCH", "SNACKS", "DINNER").contains(mealType)) {
            throw new BusinessException("Meal type must be BREAKFAST, LUNCH, SNACKS or DINNER");
        }
        Meal meal = mealRepository.save(Meal.builder()
                .menu(menu)
                .mealDate(menu.getMenuDate())
                .mealType(mealType)
                .itemsDescription(req.getItemsDescription().trim())
                .startTime(req.getStartTime())
                .endTime(req.getEndTime())
                .selectionDeadline(req.getSelectionDeadline())
                .caloriesApprox(req.getCaloriesApprox())
                .build());
        mealCountRepository.save(MealCount.builder()
                .meal(meal)
                .mealDate(meal.getMealDate())
                .mealType(meal.getMealType())
                .selectedCount(0)
                .preparedQuantity(0)
                .servedQuantity(0)
                .build());
        return toMealDto(meal, null);
    }

    public List<MenuDto> getMenus(LocalDate start, LocalDate end, CustomUserDetails actor) {
        LocalDate from = start != null ? start : LocalDate.now().minusDays(1);
        LocalDate to = end != null ? end : LocalDate.now().plusDays(6);
        Long residentId = residentRepository.findByUserId(actor.getId()).map(Resident::getId).orElse(null);
        return menuRepository.findByMenuDateBetweenOrderByMenuDateAsc(from, to).stream()
                .map(m -> toMenuDto(m, residentId))
                .toList();
    }

    public List<MealDto> getMealsByDate(LocalDate date, CustomUserDetails actor) {
        LocalDate target = date != null ? date : LocalDate.now();
        Long residentId = residentRepository.findByUserId(actor.getId()).map(Resident::getId).orElse(null);
        return mealRepository.findByMealDateOrderByStartTimeAsc(target).stream()
                .map(m -> toMealDto(m, residentId))
                .toList();
    }

    @Transactional
    public MealSelectionDto selectMeal(MealSelectionRequest req, CustomUserDetails actor) {
        Meal meal = mealRepository.findById(req.getMealId())
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found"));

        boolean isStaff = actor.hasPermission("MESS:MANAGE");
        Resident resident;
        if (req.getResidentId() != null && isStaff) {
            resident = residentRepository.findById(req.getResidentId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident not found"));
        } else {
            resident = residentRepository.findByUserId(actor.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found for user"));
        }

        boolean pastDeadline = LocalDateTime.now().isAfter(meal.getSelectionDeadline());
        boolean overrideAllowed = settingService.getBoolean("mess.allow_staff_override_after_deadline", true);

        if (pastDeadline && !(isStaff && overrideAllowed)) {
            throw new BusinessException("Meal selection deadline (" + meal.getSelectionDeadline() + ") has passed");
        }

        MealSelection selection = selectionRepository.findByMealIdAndResidentId(meal.getId(), resident.getId())
                .orElse(MealSelection.builder()
                        .meal(meal)
                        .resident(resident)
                        .mealDate(meal.getMealDate())
                        .mealType(meal.getMealType())
                        .build());

        selection.setStatus(req.isCancel() ? "CANCELLED" : "SELECTED");
        selection.setOverrideByStaff(pastDeadline && isStaff);
        selection.setSelectedAt(Instant.now());
        MealSelection saved = selectionRepository.save(selection);

        recomputeMealCount(meal);
        return toSelectionDto(saved);
    }

    @Transactional
    public MealCount updateQuantities(Long mealId, UpdateMealCountQuantitiesRequest req, Long staffUserId) {
        Meal meal = mealRepository.findById(mealId)
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found"));
        MealCount count = recomputeMealCount(meal);
        count.setPreparedQuantity(req.getPreparedQuantity());
        count.setServedQuantity(req.getServedQuantity());
        count.setUpdatedBy(staffUserId);
        count.setComputedAt(Instant.now());
        return mealCountRepository.save(count);
    }

    @Transactional
    public MealCount recomputeMealCount(Meal meal) {
        int selected = (int) selectionRepository.countByMealIdAndStatusIn(meal.getId(), List.of("SELECTED", "SERVED"));
        MealCount mc = mealCountRepository.findByMealId(meal.getId())
                .orElse(MealCount.builder()
                        .meal(meal)
                        .mealDate(meal.getMealDate())
                        .mealType(meal.getMealType())
                        .build());
        mc.setSelectedCount(selected);
        mc.setComputedAt(Instant.now());
        return mealCountRepository.save(mc);
    }

    public List<MealSelectionDto> getResidentSelections(Long residentId) {
        return selectionRepository.findByResidentIdOrderByMealDateDesc(residentId).stream()
                .map(this::toSelectionDto).toList();
    }

    public List<MealSelectionDto> getSelectionsByDate(LocalDate date) {
        return selectionRepository.findByMealDateOrderByMealTypeAsc(date != null ? date : LocalDate.now())
                .stream().map(this::toSelectionDto).toList();
    }

    @Transactional
    public WastageDto recordWastage(CreateWastageRequest req, Long staffId) {
        Meal meal = mealRepository.findById(req.getMealId())
                .orElseThrow(() -> new ResourceNotFoundException("Meal not found"));
        WastageRecord rec = wastageRepository.save(WastageRecord.builder()
                .meal(meal)
                .mealDate(meal.getMealDate())
                .mealType(meal.getMealType())
                .preparedKg(req.getPreparedKg())
                .servedKg(req.getServedKg())
                .wastageKg(req.getWastageKg())
                .reason(req.getReason())
                .recordedBy(staffId)
                .recordedAt(Instant.now())
                .build());
        auditService.logSuccess("MESS", "RECORD_WASTAGE", "WastageRecord", rec.getId(),
                "{\"wastageKg\":" + req.getWastageKg() + "}");
        return toWastageDto(rec);
    }

    public List<WastageDto> listWastage(LocalDate start, LocalDate end) {
        List<WastageRecord> list = (start != null && end != null)
                ? wastageRepository.findByMealDateBetweenOrderByMealDateDesc(start, end)
                : wastageRepository.findAllByOrderByMealDateDescRecordedAtDesc();
        return list.stream().map(this::toWastageDto).toList();
    }

    public MealPreference getPreference(Long userId) {
        Resident r = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        return preferenceRepository.findByResidentId(r.getId())
                .orElse(MealPreference.builder().residentId(r.getId()).dietaryType("VEG").build());
    }

    @Transactional
    public MealPreference updatePreference(Long userId, UpdatePreferenceRequest req) {
        Resident r = residentRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Resident profile not found"));
        MealPreference pref = preferenceRepository.findByResidentId(r.getId())
                .orElse(MealPreference.builder().residentId(r.getId()).build());
        pref.setDietaryType(req.getDietaryType().toUpperCase());
        pref.setAllergies(req.getAllergies());
        pref.setNotes(req.getNotes());
        pref.setUpdatedAt(Instant.now());
        return preferenceRepository.save(pref);
    }

    private MenuDto toMenuDto(Menu m, Long residentId) {
        List<MealDto> meals = mealRepository.findByMenuIdOrderByStartTimeAsc(m.getId()).stream()
                .map(meal -> toMealDto(meal, residentId)).toList();
        return MenuDto.builder()
                .id(m.getId())
                .menuDate(m.getMenuDate())
                .hostelId(m.getHostelId())
                .title(m.getTitle())
                .holidayFlag(m.isHolidayFlag())
                .holidayNote(m.getHolidayNote())
                .published(m.isPublished())
                .meals(meals)
                .build();
    }

    private MealDto toMealDto(Meal meal, Long residentId) {
        MealCount mc = mealCountRepository.findByMealId(meal.getId()).orElse(null);
        String myStatus = null;
        if (residentId != null) {
            myStatus = selectionRepository.findByMealIdAndResidentId(meal.getId(), residentId)
                    .map(MealSelection::getStatus).orElse(null);
        }
        int selected = mc != null ? mc.getSelectedCount()
                : (int) selectionRepository.countByMealIdAndStatusIn(meal.getId(), List.of("SELECTED", "SERVED"));
        return MealDto.builder()
                .id(meal.getId())
                .menuId(meal.getMenu().getId())
                .mealDate(meal.getMealDate())
                .mealType(meal.getMealType())
                .itemsDescription(meal.getItemsDescription())
                .startTime(meal.getStartTime())
                .endTime(meal.getEndTime())
                .selectionDeadline(meal.getSelectionDeadline())
                .caloriesApprox(meal.getCaloriesApprox())
                .selectedCount(selected)
                .preparedQuantity(mc != null ? mc.getPreparedQuantity() : 0)
                .servedQuantity(mc != null ? mc.getServedQuantity() : 0)
                .mySelectionStatus(myStatus)
                .deadlinePassed(LocalDateTime.now().isAfter(meal.getSelectionDeadline()))
                .build();
    }

    private MealSelectionDto toSelectionDto(MealSelection s) {
        return MealSelectionDto.builder()
                .id(s.getId())
                .mealId(s.getMeal().getId())
                .residentId(s.getResident().getId())
                .residentCode(s.getResident().getResidentCode())
                .residentName(s.getResident().getFullName())
                .mealDate(s.getMealDate())
                .mealType(s.getMealType())
                .status(s.getStatus())
                .overrideByStaff(s.isOverrideByStaff())
                .selectedAt(s.getSelectedAt())
                .build();
    }

    private WastageDto toWastageDto(WastageRecord w) {
        BigDecimal pct = BigDecimal.ZERO;
        if (w.getPreparedKg() != null && w.getPreparedKg().compareTo(BigDecimal.ZERO) > 0) {
            pct = w.getWastageKg().multiply(BigDecimal.valueOf(100))
                    .divide(w.getPreparedKg(), 1, RoundingMode.HALF_UP);
        }
        return WastageDto.builder()
                .id(w.getId())
                .mealId(w.getMeal().getId())
                .mealDate(w.getMealDate())
                .mealType(w.getMealType())
                .preparedKg(w.getPreparedKg())
                .servedKg(w.getServedKg())
                .wastageKg(w.getWastageKg())
                .wastagePercentage(pct)
                .reason(w.getReason())
                .recordedAt(w.getRecordedAt())
                .build();
    }
}
