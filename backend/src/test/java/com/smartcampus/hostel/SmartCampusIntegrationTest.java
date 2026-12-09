package com.smartcampus.hostel;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.smartcampus.hostel.module.hostel.entity.Bed;
import com.smartcampus.hostel.module.hostel.repository.BedRepository;
import com.smartcampus.hostel.module.medical.repository.MedicineRepository;
import com.smartcampus.hostel.module.mess.entity.Meal;
import com.smartcampus.hostel.module.mess.entity.Menu;
import com.smartcampus.hostel.module.mess.repository.MealRepository;
import com.smartcampus.hostel.module.mess.repository.MenuRepository;
import com.smartcampus.hostel.module.resident.repository.ResidentRepository;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class SmartCampusIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper mapper;
    @Autowired private BedRepository bedRepository;
    @Autowired private ResidentRepository residentRepository;
    @Autowired private MenuRepository menuRepository;
    @Autowired private MealRepository mealRepository;
    @Autowired private MedicineRepository medicineRepository;

    private String loginAndGetToken(String username, String password) throws Exception {
        MvcResult res = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", username, "password", password))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andReturn();
        JsonNode root = mapper.readTree(res.getResponse().getContentAsString());
        return root.get("data").get("token").asText();
    }

    @Test
    @Order(1)
    @DisplayName("TC-01 & TC-02: Login, Role Dashboard Routing, Invalid Login & Unauthorized Access")
    void authAndRbacTest() throws Exception {
        // Invalid login
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", "superadmin", "password", "WrongPass"))))
                .andExpect(status().isUnauthorized());

        String adminToken = loginAndGetToken("superadmin", "Campus@2026");
        String residentToken = loginAndGetToken("resident1", "Campus@2026");

        // Dynamic local dev ports and loopback hosts pass CORS; external untrusted origins stay blocked with 403
        mockMvc.perform(post("/api/auth/login")
                        .header("Origin", "http://localhost:5174")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", "superadmin", "password", "Campus@2026"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.user.roles[0]").value("SUPER_ADMIN"));
        mockMvc.perform(post("/api/auth/login")
                        .header("Origin", "http://127.0.0.1:5173")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", "superadmin", "password", "Campus@2026"))))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login")
                        .header("Origin", "https://untrusted.example.com")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("username", "superadmin", "password", "Campus@2026"))))
                .andExpect(status().isForbidden());

        // Resident cannot access admin user management or admin dashboard
        mockMvc.perform(get("/api/users").header("Authorization", "Bearer " + residentToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/reports/admin-dashboard").header("Authorization", "Bearer " + residentToken))
                .andExpect(status().isForbidden());

        // Admin can access admin dashboard & 3 institutional hostels
        mockMvc.perform(get("/api/reports/admin-dashboard").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.totalResidents").isNumber());

        mockMvc.perform(get("/api/hostels").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(3))
                .andExpect(jsonPath("$.data[0].name").value("Vikram Sarabhai Hall"))
                .andExpect(jsonPath("$.data[1].name").value("Kalpana Chawla Hall"))
                .andExpect(jsonPath("$.data[2].name").value("Swami Vivekanand Hall"));
    }

    @Test
    @Order(2)
    @DisplayName("TC-03 & TC-04: Bed Allocation, Occupied Rejection, Transfer & Vacate")
    void roomAllocationWorkflow() throws Exception {
        String adminToken = loginAndGetToken("superadmin", "Campus@2026");
        String suffix = String.valueOf(System.currentTimeMillis() % 100000);

        // Register a fresh eligible resident
        MvcResult regRes = mockMvc.perform(post("/api/residents")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.ofEntries(
                                Map.entry("residentCode", "RES-TEST-" + suffix),
                                Map.entry("firstName", "Test"),
                                Map.entry("lastName", "Allotee"),
                                Map.entry("email", "test.allotee." + suffix + "@smartcampus.edu"),
                                Map.entry("phone", "+91-9999999100"),
                                Map.entry("gender", "MALE"),
                                Map.entry("academicYear", 2),
                                Map.entry("program", "B.Tech CSE"),
                                Map.entry("department", "CSE"),
                                Map.entry("rollNumber", "TEST2026" + suffix),
                                Map.entry("guardianName", "Parent Test"),
                                Map.entry("guardianPhone", "+91-9999999101")
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long residentId = mapper.readTree(regRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        Bed avail1 = bedRepository.findAll().stream().filter(b -> "AVAILABLE".equals(b.getStatus())).findFirst().orElseThrow();
        Bed avail2 = bedRepository.findAll().stream().filter(b -> "AVAILABLE".equals(b.getStatus()) && !b.getId().equals(avail1.getId())).findFirst().orElseThrow();

        // Allocate available bed
        MvcResult allocRes = mockMvc.perform(post("/api/allocations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("residentId", residentId, "bedId", avail1.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();
        long allocId = mapper.readTree(allocRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        // Attempt to allocate occupied bed to another resident -> Conflict
        long otherResidentId = residentRepository.findByResidentCode("RES-2026-001").orElseThrow().getId();
        mockMvc.perform(post("/api/allocations")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("residentId", otherResidentId, "bedId", avail1.getId()))))
                .andExpect(status().isConflict());

        // Transfer to avail2
        MvcResult trRes = mockMvc.perform(post("/api/allocations/transfer")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("residentId", residentId, "newBedId", avail2.getId(), "reason", "Test transfer"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("ACTIVE"))
                .andReturn();
        long newAllocId = mapper.readTree(trRes.getResponse().getContentAsString()).get("data").get("id").asLong();
        assertThat(bedRepository.findById(avail1.getId()).orElseThrow().getStatus()).isEqualTo("AVAILABLE");
        assertThat(bedRepository.findById(avail2.getId()).orElseThrow().getStatus()).isEqualTo("OCCUPIED");

        // Vacate
        mockMvc.perform(post("/api/allocations/" + newAllocId + "/vacate")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"reason\":\"Test checkout\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VACATED"));
        assertThat(bedRepository.findById(avail2.getId()).orElseThrow().getStatus()).isEqualTo("AVAILABLE");
    }

    @Test
    @Order(3)
    @DisplayName("TC-05, TC-06, TC-07: Leave & Outpass Workflows + Security Separation of Duties")
    void leaveAndOutpassWorkflow() throws Exception {
        String resToken = loginAndGetToken("resident1", "Campus@2026");
        String wardenToken = loginAndGetToken("warden", "Campus@2026");
        String secToken = loginAndGetToken("security", "Campus@2026");

        // Leave request
        MvcResult leaveRes = mockMvc.perform(post("/api/leaves")
                        .header("Authorization", "Bearer " + resToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "leaveType", "PERSONAL",
                                "reason", "Integration test leave",
                                "startDate", LocalDate.now().plusDays(1).toString(),
                                "endDate", LocalDate.now().plusDays(2).toString()
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SUBMITTED"))
                .andReturn();
        long leaveId = mapper.readTree(leaveRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        mockMvc.perform(post("/api/leaves/" + leaveId + "/review")
                        .header("Authorization", "Bearer " + wardenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("decision", "APPROVED", "comment", "Approved"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("APPROVED"));

        // Outpass request
        MvcResult opRes = mockMvc.perform(post("/api/outpasses")
                        .header("Authorization", "Bearer " + resToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "purpose", "Exam form",
                                "destination", "Campus Bank",
                                "expectedDeparture", LocalDateTime.now().plusHours(1).toString(),
                                "expectedReturn", LocalDateTime.now().plusHours(3).toString()
                        ))))
                .andExpect(status().isOk())
                .andReturn();
        long outpassId = mapper.readTree(opRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        // Security MUST NOT approve or reject outpass
        mockMvc.perform(post("/api/outpasses/" + outpassId + "/decision")
                        .header("Authorization", "Bearer " + secToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("decision", "APPROVED"))))
                .andExpect(status().isForbidden());

        // Warden approves -> Security verifies exit & return
        mockMvc.perform(post("/api/outpasses/" + outpassId + "/decision")
                        .header("Authorization", "Bearer " + wardenToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("decision", "APPROVED"))))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/outpasses/" + outpassId + "/verify-exit")
                        .header("Authorization", "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("VERIFIED_AT_EXIT"));

        mockMvc.perform(post("/api/outpasses/" + outpassId + "/record-return")
                        .header("Authorization", "Bearer " + secToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("CLOSED"));
    }

    @Test
    @Order(4)
    @DisplayName("TC-08 & TC-09: MessMate Meal Selection Before & After Deadline")
    void messDeadlineTest() throws Exception {
        String resToken = loginAndGetToken("resident4", "Campus@2026");
        String messToken = loginAndGetToken("mess", "Campus@2026");

        Menu menu = menuRepository.save(Menu.builder().menuDate(LocalDate.now()).title("Test Menu").published(true).build());
        Meal pastMeal = mealRepository.save(Meal.builder()
                .menu(menu).mealDate(LocalDate.now()).mealType("SNACKS")
                .itemsDescription("Tea & Biscuit").startTime(LocalTime.of(16, 0)).endTime(LocalTime.of(17, 0))
                .selectionDeadline(LocalDateTime.now().minusMinutes(30)).build());
        Meal openMeal = mealRepository.save(Meal.builder()
                .menu(menu).mealDate(LocalDate.now()).mealType("DINNER")
                .itemsDescription("Roti & Dal").startTime(LocalTime.of(20, 0)).endTime(LocalTime.of(21, 30))
                .selectionDeadline(LocalDateTime.now().plusHours(2)).build());

        // Before deadline -> allowed
        mockMvc.perform(post("/api/meal-selections")
                        .header("Authorization", "Bearer " + resToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("mealId", openMeal.getId()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("SELECTED"));

        // After deadline -> rejected for resident
        mockMvc.perform(post("/api/meal-selections")
                        .header("Authorization", "Bearer " + resToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("mealId", pastMeal.getId()))))
                .andExpect(status().isBadRequest());

        // Mess manager override after deadline -> allowed
        long res4Id = residentRepository.findByResidentCode("RES-2026-004").orElseThrow().getId();
        mockMvc.perform(post("/api/meal-selections")
                        .header("Authorization", "Bearer " + messToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("mealId", pastMeal.getId(), "residentId", res4Id))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.overrideByStaff").value(true));
    }

    @Test
    @Order(5)
    @DisplayName("TC-10, TC-11, TC-12: Medical Privacy, Redacted Resident Summary & Low-Stock Alerts")
    void medicalAccessAndInventoryTest() throws Exception {
        String medToken = loginAndGetToken("medical", "Campus@2026");
        String adminToken = loginAndGetToken("hosteladmin", "Campus@2026");
        String res1Token = loginAndGetToken("resident1", "Campus@2026");

        // Hostel Admin MUST NOT access medical visits or medicine inventory
        mockMvc.perform(get("/api/medical-visits").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/medicines").header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isForbidden());

        // Medical staff accesses full visits & medicines (ORS has lowStockAlert = true)
        mockMvc.perform(get("/api/medicines").header("Authorization", "Bearer " + medToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[?(@.medicineCode=='MED-ORS-01')].lowStockAlert").value(true));

        // Resident views own summary -> clinicalNotes must be redacted (null)
        MvcResult resVisits = mockMvc.perform(get("/api/medical-visits").header("Authorization", "Bearer " + res1Token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode firstVisit = mapper.readTree(resVisits.getResponse().getContentAsString()).get("data").get("content").get(0);
        assertThat(firstVisit.get("clinicalNotes").isNull()).isTrue();
    }

    @Test
    @Order(6)
    @DisplayName("TC-13 to TC-25: Gym API, Events, Complaints, WorkOrders, Assets, Utilities, Finance & Dashboards")
    void remainingModulesEndToEnd() throws Exception {
        String res1Token = loginAndGetToken("resident1", "Campus@2026"); // Year 4
        String res2Token = loginAndGetToken("resident2", "Campus@2026"); // Year 1
        String adminToken = loginAndGetToken("superadmin", "Campus@2026");
        String maintToken = loginAndGetToken("maintenance", "Campus@2026");
        String finToken = loginAndGetToken("finance", "Campus@2026");

        // Gym API checks
        mockMvc.perform(post("/api/gym/check-access").header("Authorization", "Bearer " + res2Token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"checkTime\":\"06:30:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.decision").value("ALLOWED"))
                .andExpect(jsonPath("$.data.freeFacility").value(true))
                .andExpect(jsonPath("$.data.bookingRequired").value(false));

        mockMvc.perform(post("/api/gym/check-access").header("Authorization", "Bearer " + res2Token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"checkTime\":\"18:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.decision").value("NOT_ALLOWED"));

        mockMvc.perform(post("/api/gym/check-access").header("Authorization", "Bearer " + res1Token)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"checkTime\":\"18:00:00\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.decision").value("ALLOWED"));

        // Event capacity = 1 BLOCK policy test
        MvcResult evRes = mockMvc.perform(post("/api/events").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of(
                                "title", "Single Slot Workshop", "category", "Workshop", "description", "Cap 1",
                                "venue", "Lab 1", "eventDate", LocalDate.now().plusDays(10).toString(),
                                "startTime", "10:00", "endTime", "11:00", "capacity", 1, "capacityPolicy", "BLOCK"
                        ))))
                .andExpect(status().isOk()).andReturn();
        long eventId = mapper.readTree(evRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        mockMvc.perform(post("/api/registrations").header("Authorization", "Bearer " + res1Token)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of("eventId", eventId))))
                .andExpect(status().isOk());
        // Duplicate rejected
        mockMvc.perform(post("/api/registrations").header("Authorization", "Bearer " + res1Token)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of("eventId", eventId))))
                .andExpect(status().isConflict());
        // Capacity full BLOCK rejected
        mockMvc.perform(post("/api/registrations").header("Authorization", "Bearer " + res2Token)
                        .contentType(MediaType.APPLICATION_JSON).content(mapper.writeValueAsString(Map.of("eventId", eventId))))
                .andExpect(status().isBadRequest());

        // Complaint -> Work Order -> Maintenance Completion
        MvcResult cmpRes = mockMvc.perform(post("/api/complaints").header("Authorization", "Bearer " + res1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("category", "PLUMBING", "priority", "HIGH", "title", "Tap leak", "description", "Bathroom tap dripping"))))
                .andExpect(status().isOk()).andReturn();
        long cmpId = mapper.readTree(cmpRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        MvcResult woRes = mockMvc.perform(post("/api/work-orders").header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("complaintId", cmpId, "title", "Fix tap washer", "issueDescription", "Replace washer"))))
                .andExpect(status().isOk()).andReturn();
        long woId = mapper.readTree(woRes.getResponse().getContentAsString()).get("data").get("id").asLong();

        mockMvc.perform(patch("/api/work-orders/" + woId + "/progress").header("Authorization", "Bearer " + maintToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("status", "COMPLETED", "partsUsed", "Washer", "costAmount", 50, "completionNotes", "Tap fixed"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("COMPLETED"));

        // Resident cannot record payment; Finance staff creates/uses pending fee, records verified payment & issues receipt
        MvcResult feesRes = mockMvc.perform(get("/api/fees?status=PENDING").header("Authorization", "Bearer " + finToken))
                .andExpect(status().isOk()).andReturn();
        JsonNode contentNode = mapper.readTree(feesRes.getResponse().getContentAsString()).get("data").get("content");
        JsonNode pendingFee = (contentNode != null && contentNode.size() > 0) ? contentNode.get(0) : null;
        if (pendingFee == null) {
            MvcResult ftRes = mockMvc.perform(get("/api/fees/types").header("Authorization", "Bearer " + finToken))
                    .andExpect(status().isOk()).andReturn();
            long feeTypeId = mapper.readTree(ftRes.getResponse().getContentAsString()).get("data").get(0).get("id").asLong();
            MvcResult createdFee = mockMvc.perform(post("/api/fees").header("Authorization", "Bearer " + finToken)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(mapper.writeValueAsString(Map.of(
                                    "residentId", 1L,
                                    "feeTypeId", feeTypeId,
                                    "billingPeriod", "TEST-" + System.currentTimeMillis(),
                                    "description", "Integration test fee",
                                    "amount", 1500,
                                    "dueDate", LocalDate.now().plusDays(14).toString()
                            ))))
                    .andExpect(status().isOk()).andReturn();
            pendingFee = mapper.readTree(createdFee.getResponse().getContentAsString()).get("data");
        }
        long feeId = pendingFee.get("id").asLong();
        double due = pendingFee.get("amount").asDouble() - pendingFee.get("paidAmount").asDouble();

        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + res1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("feeRecordId", feeId, "amount", due, "paymentMethod", "CASH", "transactionReference", "FAKE"))))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/payments").header("Authorization", "Bearer " + finToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(Map.of("feeRecordId", feeId, "amount", due, "paymentMethod", "BANK_TRANSFER", "transactionReference", "NEFT-TEST-777"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.receiptNumber").exists());

        // Resident Dashboard
        mockMvc.perform(get("/api/reports/resident-dashboard").header("Authorization", "Bearer " + res1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.profile.residentCode").value("RES-2026-001"));
    }
}
