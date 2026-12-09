package com.smartcampus.hostel.config;

import com.smartcampus.hostel.module.asset.entity.Asset;
import com.smartcampus.hostel.module.asset.repository.AssetRepository;
import com.smartcampus.hostel.module.auth.entity.Role;
import com.smartcampus.hostel.module.auth.entity.User;
import com.smartcampus.hostel.module.auth.repository.RoleRepository;
import com.smartcampus.hostel.module.auth.repository.UserRepository;
import com.smartcampus.hostel.module.complaint.entity.Complaint;
import com.smartcampus.hostel.module.complaint.entity.ComplaintStatusHistory;
import com.smartcampus.hostel.module.complaint.repository.ComplaintRepository;
import com.smartcampus.hostel.module.complaint.repository.ComplaintStatusHistoryRepository;
import com.smartcampus.hostel.module.event.entity.Event;
import com.smartcampus.hostel.module.event.entity.EventRegistration;
import com.smartcampus.hostel.module.event.repository.EventRegistrationRepository;
import com.smartcampus.hostel.module.event.repository.EventRepository;
import com.smartcampus.hostel.module.finance.entity.*;
import com.smartcampus.hostel.module.finance.repository.*;
import com.smartcampus.hostel.module.gym.entity.Exercise;
import com.smartcampus.hostel.module.gym.entity.WorkoutProgram;
import com.smartcampus.hostel.module.gym.entity.WorkoutSession;
import com.smartcampus.hostel.module.gym.repository.ExerciseRepository;
import com.smartcampus.hostel.module.gym.repository.WorkoutProgramRepository;
import com.smartcampus.hostel.module.gym.repository.WorkoutSessionRepository;
import com.smartcampus.hostel.module.hostel.entity.*;
import com.smartcampus.hostel.module.hostel.repository.*;
import com.smartcampus.hostel.module.maintenance.entity.WorkOrder;
import com.smartcampus.hostel.module.maintenance.repository.WorkOrderRepository;
import com.smartcampus.hostel.module.medical.entity.MedicalVisit;
import com.smartcampus.hostel.module.medical.entity.Medicine;
import com.smartcampus.hostel.module.medical.entity.Prescription;
import com.smartcampus.hostel.module.medical.entity.StockMovement;
import com.smartcampus.hostel.module.medical.repository.MedicalVisitRepository;
import com.smartcampus.hostel.module.medical.repository.MedicineRepository;
import com.smartcampus.hostel.module.medical.repository.StockMovementRepository;
import com.smartcampus.hostel.module.mess.entity.*;
import com.smartcampus.hostel.module.mess.repository.*;
import com.smartcampus.hostel.module.notification.service.NotificationService;
import com.smartcampus.hostel.module.resident.entity.*;
import com.smartcampus.hostel.module.resident.repository.*;
import com.smartcampus.hostel.module.sports.entity.*;
import com.smartcampus.hostel.module.sports.repository.*;
import com.smartcampus.hostel.module.utility.entity.*;
import com.smartcampus.hostel.module.utility.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * Development / Demonstration data seeder.
 * Only executes when app.seed-demo-data=true and users table is empty.
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true")
@RequiredArgsConstructor
public class DemoDataSeeder implements CommandLineRunner {

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final HostelRepository hostelRepository;
    private final BuildingRepository buildingRepository;
    private final FloorRepository floorRepository;
    private final RoomRepository roomRepository;
    private final BedRepository bedRepository;
    private final ResidentRepository residentRepository;
    private final RoomAllocationRepository allocationRepository;
    private final AttendanceRepository attendanceRepository;
    private final LeaveRequestRepository leaveRepository;
    private final OutpassRepository outpassRepository;
    private final MenuRepository menuRepository;
    private final MealRepository mealRepository;
    private final MealSelectionRepository mealSelectionRepository;
    private final MealCountRepository mealCountRepository;
    private final WastageRecordRepository wastageRepository;
    private final MedicineRepository medicineRepository;
    private final MedicalVisitRepository medicalVisitRepository;
    private final StockMovementRepository stockMovementRepository;
    private final FacilityRepository facilityRepository;
    private final EquipmentRepository equipmentRepository;
    private final TeamRepository teamRepository;
    private final ActivityRepository activityRepository;
    private final EventRepository eventRepository;
    private final EventRegistrationRepository eventRegRepository;
    private final ComplaintRepository complaintRepository;
    private final ComplaintStatusHistoryRepository complaintHistoryRepository;
    private final WorkOrderRepository workOrderRepository;
    private final AssetRepository assetRepository;
    private final UtilityMeterRepository utilityMeterRepository;
    private final UtilityReadingRepository utilityReadingRepository;
    private final UtilityExpenseRepository utilityExpenseRepository;
    private final FeeTypeRepository feeTypeRepository;
    private final FeeRecordRepository feeRecordRepository;
    private final PaymentRepository paymentRepository;
    private final ReceiptRepository receiptRepository;
    private final WorkoutProgramRepository workoutProgramRepository;
    private final WorkoutSessionRepository workoutSessionRepository;
    private final NotificationService notificationService;

    @Override
    @Transactional
    public void run(String... args) {
        if (userRepository.count() > 0) {
            return;
        }
        log.info("Seeding SMART CAMPUS OS initial demo users and sample records...");

        String hash = passwordEncoder.encode("Campus@2026");

        User superAdmin = createUser("superadmin", "superadmin@smartcampus.edu", "Dr. Arvind Verma", "+91-9810000001", "SUPER_ADMIN", hash);
        User hostelAdmin = createUser("hosteladmin", "hosteladmin@smartcampus.edu", "Rajesh Sharma", "+91-9810000002", "HOSTEL_ADMIN", hash);
        User warden = createUser("warden", "warden@smartcampus.edu", "Prof. Meena Kulkarni", "+91-9810000003", "WARDEN", hash);
        User messMgr = createUser("mess", "mess@smartcampus.edu", "Suresh Tiwari", "+91-9810000004", "MESS_MANAGER", hash);
        User medStaff = createUser("medical", "medical@smartcampus.edu", "Dr. Priya Nair", "+91-9810000005", "MEDICAL_STAFF", hash);
        User security = createUser("security", "security@smartcampus.edu", "Inspector Vikram Rathore", "+91-9810000006", "SECURITY_STAFF", hash);
        User maintStaff = createUser("maintenance", "maintenance@smartcampus.edu", "Ramesh Yadav", "+91-9810000007", "MAINTENANCE_STAFF", hash);
        User sportsStaff = createUser("sports", "sports@smartcampus.edu", "Coach Arjun Singh", "+91-9810000008", "SPORTS_GYM_STAFF", hash);
        User invMgr = createUser("inventory", "inventory@smartcampus.edu", "Kavita Joshi", "+91-9810000009", "INVENTORY_MANAGER", hash);
        User finStaff = createUser("finance", "finance@smartcampus.edu", "Nitin Agarwal", "+91-9810000010", "FINANCE_STAFF", hash);

        // Hostel Hierarchy: 3 Institutional Hostels -> Buildings -> Floors -> Rooms -> Beds
        Hostel aryabhatta = hostelRepository.save(Hostel.builder()
                .code("H-ARYA").name("Vikram Sarabhai Hall").hostelType("SENIOR_BOYS")
                .address("Senior Boys Block — North Campus").wardenUserId(warden.getId()).totalCapacity(16).status("ACTIVE").build());
        Hostel gargi = hostelRepository.save(Hostel.builder()
                .code("H-GARG").name("Kalpana Chawla Hall").hostelType("GIRLS")
                .address("Girls Hostel Block — East Campus").wardenUserId(warden.getId()).totalCapacity(8).status("ACTIVE").build());
        Hostel vivekanand = hostelRepository.save(Hostel.builder()
                .code("H-SVH").name("Swami Vivekanand Hall").hostelType("JUNIOR_BOYS")
                .address("First Year Boys Block — West Campus").wardenUserId(warden.getId()).totalCapacity(8).status("ACTIVE").build());

        Building ab1 = buildingRepository.save(Building.builder().hostel(aryabhatta).code("B-A").name("Alpha Wing").totalFloors(2).status("ACTIVE").build());
        Building gb1 = buildingRepository.save(Building.builder().hostel(gargi).code("B-G").name("Lotus Wing").totalFloors(2).status("ACTIVE").build());
        Building vb1 = buildingRepository.save(Building.builder().hostel(vivekanand).code("B-SV1").name("Junior Wing").totalFloors(1).status("ACTIVE").build());

        Floor af1 = floorRepository.save(Floor.builder().building(ab1).floorNumber(1).name("First Floor").status("ACTIVE").build());
        Floor af2 = floorRepository.save(Floor.builder().building(ab1).floorNumber(2).name("Second Floor").status("ACTIVE").build());
        Floor gf1 = floorRepository.save(Floor.builder().building(gb1).floorNumber(1).name("First Floor").status("ACTIVE").build());
        Floor vf1 = floorRepository.save(Floor.builder().building(vb1).floorNumber(1).name("Ground Floor").status("ACTIVE").build());
        for (int r = 101; r <= 104; r++) {
            Room room = roomRepository.save(Room.builder().floor(vf1).roomNumber("SV-" + r).roomType("DOUBLE").capacity(2).amenities("Wi-Fi, Study Desk, Fan, Wardrobe").status("ACTIVE").build());
            bedRepository.save(Bed.builder().room(room).bedNumber("B1").status("AVAILABLE").build());
            bedRepository.save(Bed.builder().room(room).bedNumber("B2").status("AVAILABLE").build());
        }

        List<Bed> aryaBeds = new ArrayList<>();
        for (int r = 101; r <= 104; r++) {
            Room room = roomRepository.save(Room.builder().floor(af1).roomNumber("A-" + r).roomType("DOUBLE").capacity(2).amenities("Wi-Fi, Study Desk, Fan, Wardrobe").status("ACTIVE").build());
            aryaBeds.add(bedRepository.save(Bed.builder().room(room).bedNumber("B1").status("AVAILABLE").build()));
            aryaBeds.add(bedRepository.save(Bed.builder().room(room).bedNumber("B2").status("AVAILABLE").build()));
        }
        for (int r = 201; r <= 204; r++) {
            Room room = roomRepository.save(Room.builder().floor(af2).roomNumber("A-" + r).roomType("DOUBLE").capacity(2).amenities("Wi-Fi, AC, Study Desk").status("ACTIVE").build());
            aryaBeds.add(bedRepository.save(Bed.builder().room(room).bedNumber("B1").status("AVAILABLE").build()));
            aryaBeds.add(bedRepository.save(Bed.builder().room(room).bedNumber("B2").status("AVAILABLE").build()));
        }
        List<Bed> gargiBeds = new ArrayList<>();
        for (int r = 101; r <= 104; r++) {
            Room room = roomRepository.save(Room.builder().floor(gf1).roomNumber("G-" + r).roomType("DOUBLE").capacity(2).amenities("Wi-Fi, Study Desk, Balcony").status("ACTIVE").build());
            gargiBeds.add(bedRepository.save(Bed.builder().room(room).bedNumber("B1").status("AVAILABLE").build()));
            gargiBeds.add(bedRepository.save(Bed.builder().room(room).bedNumber("B2").status("AVAILABLE").build()));
        }

        // Residents across years 1, 2, 3, 4 (matching Project Group 06 & sample residents)
        User resUser1 = createUser("resident1", "vikrant@smartcampus.edu", "Vikrant Kumar", "+91-9811110001", "RESIDENT", hash);
        User resUser2 = createUser("resident2", "mridul@smartcampus.edu", "Mridul Upadhyay", "+91-9811110002", "RESIDENT", hash);
        User resUser3 = createUser("resident3", "vishakha@smartcampus.edu", "Vishakha Singh", "+91-9811110003", "RESIDENT", hash);
        User resUser4 = createUser("resident4", "ashish@smartcampus.edu", "Ashish Chahar", "+91-9811110004", "RESIDENT", hash);
        User resUser5 = createUser("resident5", "ananya@smartcampus.edu", "Ananya Sharma", "+91-9811110005", "RESIDENT", hash);

        Resident r1 = createResident(resUser1, "RES-2026-001", "Vikrant", "Kumar", "vikrant@smartcampus.edu", "+91-9811110001", "MALE", 4, "B.Tech CSE", "Computer Science", "2300640100133", aryabhatta.getId());
        Resident r2 = createResident(resUser2, "RES-2026-002", "Mridul", "Upadhyay", "mridul@smartcampus.edu", "+91-9811110002", "MALE", 1, "B.Tech CSE", "Computer Science", "2300640100074", aryabhatta.getId());
        Resident r3 = createResident(resUser3, "RES-2026-003", "Vishakha", "Singh", "vishakha@smartcampus.edu", "+91-9811110003", "FEMALE", 3, "B.Tech CSE", "Computer Science", "2300640100134", gargi.getId());
        Resident r4 = createResident(resUser4, "RES-2026-004", "Ashish", "Chahar", "ashish@smartcampus.edu", "+91-9811110004", "MALE", 2, "B.Tech CSE", "Computer Science", "2300640100030", aryabhatta.getId());
        Resident r5 = createResident(resUser5, "RES-2026-005", "Ananya", "Sharma", "ananya@smartcampus.edu", "+91-9811110005", "FEMALE", 1, "B.Tech ECE", "Electronics", "2600640100012", gargi.getId());

        // Allocate beds to r1..r5
        allocateDemo(r1, aryaBeds.get(0), superAdmin.getId());
        allocateDemo(r2, aryaBeds.get(1), superAdmin.getId());
        allocateDemo(r4, aryaBeds.get(2), superAdmin.getId());
        allocateDemo(r3, gargiBeds.get(0), superAdmin.getId());
        allocateDemo(r5, gargiBeds.get(1), superAdmin.getId());
        aryaBeds.get(15).setStatus("MAINTENANCE");
        bedRepository.save(aryaBeds.get(15));

        // Attendance, Leave & Outpass
        LocalDate today = LocalDate.now();
        for (Resident r : List.of(r1, r2, r3, r4, r5)) {
            attendanceRepository.save(Attendance.builder().resident(r).attendanceDate(today).status("PRESENT").markedBy(warden.getId()).build());
            attendanceRepository.save(Attendance.builder().resident(r).attendanceDate(today.minusDays(1)).status("PRESENT").markedBy(warden.getId()).build());
        }
        leaveRepository.save(LeaveRequest.builder().resident(r2).leaveType("HOME_VISIT").reason("Family function in Mathura").startDate(today.plusDays(2)).endDate(today.plusDays(4)).status("SUBMITTED").build());
        leaveRepository.save(LeaveRequest.builder().resident(r1).leaveType("ACADEMIC").reason("Hackathon participation").startDate(today.minusDays(5)).endDate(today.minusDays(3)).status("APPROVED").reviewerId(warden.getId()).reviewedAt(Instant.now()).build());

        outpassRepository.save(Outpass.builder().resident(r1).outpassCode("OP-100101").purpose("Bookstore & stationery").destination("Mathura City Center").expectedDeparture(LocalDateTime.now().plusHours(1)).expectedReturn(LocalDateTime.now().plusHours(4)).status("APPROVED").approvedBy(warden.getId()).approvedAt(Instant.now()).build());
        outpassRepository.save(Outpass.builder().resident(r4).outpassCode("OP-100102").purpose("Medical checkup outside").destination("City Hospital").expectedDeparture(LocalDateTime.now().plusHours(2)).expectedReturn(LocalDateTime.now().plusHours(5)).status("PENDING_APPROVAL").build());

        // MessMate Menus, Meals, Counts & Wastage
        Menu todayMenu = menuRepository.save(Menu.builder().menuDate(today).title("Balanced Campus Menu").published(true).createdBy(messMgr.getId()).build());
        Meal bfast = mealRepository.save(Meal.builder().menu(todayMenu).mealDate(today).mealType("BREAKFAST").itemsDescription("Aloo Paratha, Curd, Poha, Masala Tea, Banana").startTime(LocalTime.of(7, 30)).endTime(LocalTime.of(9, 30)).selectionDeadline(LocalDateTime.of(today, LocalTime.of(23, 59))).caloriesApprox(520).build());
        Meal lunch = mealRepository.save(Meal.builder().menu(todayMenu).mealDate(today).mealType("LUNCH").itemsDescription("Dal Tadka, Paneer Butter Masala, Jeera Rice, Roti, Salad").startTime(LocalTime.of(12, 30)).endTime(LocalTime.of(14, 30)).selectionDeadline(LocalDateTime.of(today, LocalTime.of(23, 59))).caloriesApprox(740).build());
        Meal snacks = mealRepository.save(Meal.builder().menu(todayMenu).mealDate(today).mealType("SNACKS").itemsDescription("Samosa, Mint Chutney, Ginger Tea").startTime(LocalTime.of(17, 0)).endTime(LocalTime.of(18, 15)).selectionDeadline(LocalDateTime.of(today, LocalTime.of(23, 59))).caloriesApprox(320).build());
        Meal dinner = mealRepository.save(Meal.builder().menu(todayMenu).mealDate(today).mealType("DINNER").itemsDescription("Mix Veg, Rajma Masala, Steamed Rice, Phulka, Gulab Jamun").startTime(LocalTime.of(19, 30)).endTime(LocalTime.of(21, 30)).selectionDeadline(LocalDateTime.of(today, LocalTime.of(23, 59))).caloriesApprox(680).build());

        for (Meal m : List.of(bfast, lunch, snacks, dinner)) {
            mealSelectionRepository.save(MealSelection.builder().meal(m).resident(r1).mealDate(today).mealType(m.getMealType()).status("SELECTED").build());
            mealSelectionRepository.save(MealSelection.builder().meal(m).resident(r2).mealDate(today).mealType(m.getMealType()).status("SELECTED").build());
            mealSelectionRepository.save(MealSelection.builder().meal(m).resident(r3).mealDate(today).mealType(m.getMealType()).status("SELECTED").build());
            mealCountRepository.save(MealCount.builder().meal(m).mealDate(today).mealType(m.getMealType()).selectedCount(3).preparedQuantity(5).servedQuantity(m.getMealType().equals("BREAKFAST") ? 3 : 0).build());
        }
        wastageRepository.save(WastageRecord.builder().meal(bfast).mealDate(today.minusDays(1)).mealType("LUNCH").preparedKg(new BigDecimal("42.50")).servedKg(new BigDecimal("39.80")).wastageKg(new BigDecimal("2.70")).reason("Mid-week afternoon excursion").recordedBy(messMgr.getId()).build());
        wastageRepository.save(WastageRecord.builder().meal(dinner).mealDate(today.minusDays(1)).mealType("DINNER").preparedKg(new BigDecimal("38.00")).servedKg(new BigDecimal("36.50")).wastageKg(new BigDecimal("1.50")).reason("Normal variance").recordedBy(messMgr.getId()).build());

        // Dispensary Medicines & Medical Visit
        Medicine med1 = medicineRepository.save(Medicine.builder().medicineCode("MED-PCM-500").name("Paracetamol 500mg").category("Analgesic").unit("Tablets").currentStock(120).reorderLevel(30).batchNumber("B2026-01").expiryDate(today.plusMonths(8)).unitCost(new BigDecimal("2.50")).build());
        Medicine med2 = medicineRepository.save(Medicine.builder().medicineCode("MED-ORS-01").name("ORS Hydration Sachet").category("Electrolytes").unit("Sachets").currentStock(8).reorderLevel(15).batchNumber("B2026-09").expiryDate(today.plusDays(18)).unitCost(new BigDecimal("18.00")).build());
        stockMovementRepository.save(StockMovement.builder().medicine(med1).movementType("IN").quantity(120).balanceAfter(120).remarks("Opening dispensary stock").performedBy(medStaff.getId()).build());
        stockMovementRepository.save(StockMovement.builder().medicine(med2).movementType("IN").quantity(8).balanceAfter(8).remarks("Opening stock (low stock alert test)").performedBy(medStaff.getId()).build());

        MedicalVisit mv = MedicalVisit.builder().resident(r1).visitCode("MV-9001").symptoms("Mild fever and fatigue").diagnosis("Viral pyrexia").emergency(false).clinicalNotes("Temp 100.4F; hydration advised; follow up in 48h").residentSummary("Rest for 2 days, take Paracetamol after meals and stay hydrated.").treatedBy(medStaff.getId()).build();
        mv.getPrescriptions().add(Prescription.builder().medicalVisit(mv).medicine(med1).medicineName("Paracetamol 500mg").dosage("1 tab").frequency("Twice daily").durationDays(3).quantityDispensed(6).instructions("After meals").build());
        medicalVisitRepository.save(mv);

        // Sports
        Facility court = facilityRepository.save(Facility.builder().code("SPT-BB1").name("Main Basketball Court").facilityType("COURT").location("Central Sports Complex").capacity(24).build());
        Facility ground = facilityRepository.save(Facility.builder().code("SPT-CR1").name("Hostel Cricket Ground").facilityType("GROUND").location("South Lawn").capacity(40).build());
        equipmentRepository.save(Equipment.builder().equipmentCode("EQ-BB-01").name("Spalding Basketballs").facility(court).category("Ball").totalQuantity(10).availableQuantity(8).build());
        equipmentRepository.save(Equipment.builder().equipmentCode("EQ-BD-01").name("Yonex Badminton Sets").facility(court).category("Racket").totalQuantity(12).availableQuantity(12).build());
        Team team = teamRepository.save(Team.builder().name("Aryabhatta Hoopers").sportType("Basketball").captainResidentId(r1.getId()).coachName("Coach Arjun Singh").build());
        activityRepository.save(Activity.builder().title("Evening Basketball Practice").activityType("PRACTICE").facility(court).team(team).scheduledDate(today.plusDays(1)).startTime(LocalTime.of(17, 30)).endTime(LocalTime.of(19, 0)).description("Drills and 5v5 scrimmage").createdBy(sportsStaff.getId()).build());
        activityRepository.save(Activity.builder().title("Inter-Hostel Cricket Cup").activityType("COMPETITION").facility(ground).scheduledDate(today.plusDays(5)).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(16, 0)).description("Annual inter-hostel knockout tournament").createdBy(sportsStaff.getId()).build());

        // Events
        Event ev1 = eventRepository.save(Event.builder().title("Smart Campus Tech Hackathon 2026").category("Technical").description("24-hour campus innovation sprint on smart campus automation.").venue("Main Auditorium").eventDate(today.plusDays(7)).startTime(LocalTime.of(9, 0)).endTime(LocalTime.of(18, 0)).capacity(60).capacityPolicy("WAITLIST").announcement("Bring student ID and laptop!").createdBy(hostelAdmin.getId()).build());
        eventRepository.save(Event.builder().title("Hostel Cultural Night").category("Cultural").description("Music, drama and hostel community dinner.").venue("Central Amphitheatre").eventDate(today.plusDays(12)).startTime(LocalTime.of(18, 30)).endTime(LocalTime.of(22, 0)).capacity(150).capacityPolicy("BLOCK").createdBy(warden.getId()).build());
        eventRegRepository.save(EventRegistration.builder().event(ev1).resident(r1).status("REGISTERED").build());

        // Assets, Complaints & Work Orders
        Asset fanAsset = assetRepository.save(Asset.builder().assetCode("AST-FAN-101").name("Crompton Ceiling Fan").category("FAN").hostelId(aryabhatta.getId()).roomId(aryaBeds.get(0).getRoom().getId()).locationLabel("Aryabhatta / A-101").conditionStatus("FAIR").lifecycleStatus("UNDER_MAINTENANCE").purchaseDate(today.minusYears(1)).purchaseCost(new BigDecimal("2800.00")).build());
        assetRepository.save(Asset.builder().assetCode("AST-DSK-101").name("Engineered Wood Study Desk").category("TABLE").hostelId(aryabhatta.getId()).roomId(aryaBeds.get(0).getRoom().getId()).locationLabel("Aryabhatta / A-101").conditionStatus("GOOD").lifecycleStatus("ASSIGNED").assignedToResidentId(r1.getId()).purchaseDate(today.minusYears(1)).purchaseCost(new BigDecimal("4500.00")).build());

        Complaint cmp = complaintRepository.save(Complaint.builder().ticketNumber("CMP-5001").resident(r1).roomId(aryaBeds.get(0).getRoom().getId()).category("ELECTRICAL").priority("HIGH").title("Ceiling fan regulator humming & slow speed").description("Fan in room A-101 runs very slowly even at level 5.").status("ASSIGNED").assignedToUserId(maintStaff.getId()).build());
        complaintHistoryRepository.save(ComplaintStatusHistory.builder().complaint(cmp).fromStatus(null).toStatus("OPEN").changedBy(resUser1.getId()).comment("Submitted").build());
        complaintHistoryRepository.save(ComplaintStatusHistory.builder().complaint(cmp).fromStatus("OPEN").toStatus("ASSIGNED").changedBy(warden.getId()).comment("Assigned to Maintenance Staff").build());

        workOrderRepository.save(WorkOrder.builder().workOrderNumber("WO-3001").complaintId(cmp.getId()).roomId(aryaBeds.get(0).getRoom().getId()).assetId(fanAsset.getId()).hostelId(aryabhatta.getId()).workType("CORRECTIVE").priority("HIGH").title("Inspect & replace fan capacitor in A-101").issueDescription("Linked to CMP-5001").assignedToUserId(maintStaff.getId()).status("ASSIGNED").scheduledDate(today).createdBy(warden.getId()).build());

        // Utilities (Electricity & Water)
        UtilityMeter elecMeter = utilityMeterRepository.save(UtilityMeter.builder().meterCode("MTR-ELEC-ARYA").utilityType("ELECTRICITY").hostelId(aryabhatta.getId()).buildingId(ab1.getId()).locationDescription("Aryabhatta Alpha Wing Main").unit("KWH").build());
        UtilityMeter waterMeter = utilityMeterRepository.save(UtilityMeter.builder().meterCode("MTR-WTR-ARYA").utilityType("WATER").hostelId(aryabhatta.getId()).buildingId(ab1.getId()).locationDescription("Aryabhatta Overhead Tank").unit("KL").build());
        UtilityReading er1 = utilityReadingRepository.save(UtilityReading.builder().meter(elecMeter).readingDate(today.minusMonths(2)).billingMonth(today.minusMonths(2).toString().substring(0, 7)).previousReading(new BigDecimal("10000")).currentReading(new BigDecimal("14200")).consumption(new BigDecimal("4200")).recordedBy(maintStaff.getId()).build());
        UtilityReading er2 = utilityReadingRepository.save(UtilityReading.builder().meter(elecMeter).readingDate(today.minusMonths(1)).billingMonth(today.minusMonths(1).toString().substring(0, 7)).previousReading(new BigDecimal("14200")).currentReading(new BigDecimal("18650")).consumption(new BigDecimal("4450")).recordedBy(maintStaff.getId()).build());
        utilityReadingRepository.save(UtilityReading.builder().meter(waterMeter).readingDate(today.minusMonths(1)).billingMonth(today.minusMonths(1).toString().substring(0, 7)).previousReading(new BigDecimal("1200")).currentReading(new BigDecimal("1560")).consumption(new BigDecimal("360")).recordedBy(maintStaff.getId()).build());
        utilityExpenseRepository.save(UtilityExpense.builder().meter(elecMeter).utilityReadingId(er2.getId()).billingMonth(er2.getBillingMonth()).ratePerUnit(new BigDecimal("8.50")).amount(new BigDecimal("37825.00")).status("VERIFIED").recordedBy(finStaff.getId()).build());

        // Finance: FeeTypes, FeeRecords, Verified Payment & Receipt
        FeeType hostelFee = feeTypeRepository.save(FeeType.builder().code("FEE-HOSTEL-SEM").name("Semester Hostel Accommodation Fee").category("HOSTEL").defaultAmount(new BigDecimal("35000.00")).description("Semester room and facility charges (gym & sports free)").build());
        FeeType messFee = feeTypeRepository.save(FeeType.builder().code("FEE-MESS-SEM").name("Semester Mess Advance").category("MESS").defaultAmount(new BigDecimal("18000.00")).description("Semester MessMate dining charges").build());

        FeeRecord fr1 = feeRecordRepository.save(FeeRecord.builder().resident(r1).feeType(hostelFee).billingPeriod("2026-ODD-SEM").amount(new BigDecimal("35000.00")).paidAmount(new BigDecimal("35000.00")).dueDate(today.minusDays(10)).status("PAID").createdBy(finStaff.getId()).build());
        feeRecordRepository.save(FeeRecord.builder().resident(r1).feeType(messFee).billingPeriod("2026-ODD-SEM").amount(new BigDecimal("18000.00")).paidAmount(BigDecimal.ZERO).dueDate(today.plusDays(15)).status("PENDING").createdBy(finStaff.getId()).build());
        feeRecordRepository.save(FeeRecord.builder().resident(r2).feeType(hostelFee).billingPeriod("2026-ODD-SEM").amount(new BigDecimal("35000.00")).paidAmount(BigDecimal.ZERO).dueDate(today.plusDays(15)).status("PENDING").createdBy(finStaff.getId()).build());

        Payment p1 = paymentRepository.save(Payment.builder().feeRecord(fr1).residentId(r1.getId()).amount(new BigDecimal("35000.00")).paymentMethod("BANK_TRANSFER").transactionReference("NEFT-2026-88421").verificationStatus("VERIFIED").verifiedBy(finStaff.getId()).verifiedAt(Instant.now()).remarks("Verified against bank statement").build());
        receiptRepository.save(Receipt.builder().receiptNumber("RCPT-2026001").payment(p1).residentId(r1.getId()).feeRecordId(fr1.getId()).amount(new BigDecimal("35000.00")).issuedBy(finStaff.getId()).notes("Verified Hostel Fee").build());

        // Sample Completed Workout Session for r1
        WorkoutProgram prog = workoutProgramRepository.findAll().stream().findFirst().orElse(null);
        workoutSessionRepository.save(WorkoutSession.builder().resident(r1).program(prog).sessionDate(today.minusDays(1)).title("Upper Body Push/Pull").warmupNotes("5 min dynamic shoulder mobility").cooldownNotes("Static chest & hamstring stretch").durationMinutes(50).restSeconds(60).status("COMPLETED").completedAt(Instant.now()).build());

        // Welcome Notice
        notificationService.publishNotice(
                "Welcome to SMART CAMPUS OS",
                "Gym facility is FREE for all residents: 06:00-08:00 AM (Years 1-4) and 05:00-08:00 PM (Years 2-4). Select your daily MessMate meals before cutoff!",
                "HOSTEL", null, null, true, superAdmin.getId());

        log.info("Demo seed completed successfully.");
    }

    private User createUser(String username, String email, String fullName, String phone, String roleCode, String passwordHash) {
        Role role = roleRepository.findByCode(roleCode)
                .orElseThrow(() -> new IllegalStateException("Role missing: " + roleCode));
        return userRepository.save(User.builder()
                .username(username)
                .email(email)
                .passwordHash(passwordHash)
                .fullName(fullName)
                .phone(phone)
                .status("ACTIVE")
                .roles(Set.of(role))
                .build());
    }

    private Resident createResident(User user, String code, String first, String last, String email, String phone,
                                    String gender, int year, String program, String dept, String roll, Long hostelId) {
        return residentRepository.save(Resident.builder()
                .user(user).residentCode(code).firstName(first).lastName(last).email(email).phone(phone)
                .gender(gender).academicYear(year).program(program).department(dept).rollNumber(roll)
                .guardianName("Parent of " + first).guardianPhone("+91-9900000000").eligibilityStatus("ELIGIBLE")
                .admissionDate(LocalDate.now().minusMonths(4)).assignedHostelId(hostelId).build());
    }

    private void allocateDemo(Resident r, Bed bed, Long actorId) {
        allocationRepository.save(RoomAllocation.builder()
                .resident(r).bed(bed).room(bed.getRoom()).hostel(bed.getRoom().getFloor().getBuilding().getHostel())
                .status("ACTIVE").allocatedAt(Instant.now()).allocatedBy(actorId).build());
        bed.setStatus("OCCUPIED");
        bedRepository.save(bed);
    }
}
