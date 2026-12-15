package com.wildbite;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class WildBiteApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void contextLoadsAndPublicEndpointsWork() throws Exception {
        mockMvc.perform(get("/api/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"))
                .andExpect(jsonPath("$.database.status").value("CONNECTED"));

        mockMvc.perform(get("/api/destinations"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));

        mockMvc.perform(get("/api/animals"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(4))));

        mockMvc.perform(get("/api/cafe/menu"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(7))));

        mockMvc.perform(get("/api/offers/active"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(3))));
    }

    @Test
    void fullEndToEndUserSafariCafeEmergencyAndAdminFlowsWork() throws Exception {
        // 1. Register a new tourist user
        MvcResult regResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Aarav Explorer",
                                "email", "aarav@example.com",
                                "phone", "+91-9876543210",
                                "password", "WildPass123"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.user.role").value("ROLE_USER"))
                .andReturn();

        JsonNode regJson = objectMapper.readTree(regResult.getResponse().getContentAsString());
        String userToken = regJson.get("token").asText();

        // 2. Duplicate registration rejected
        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Duplicate",
                                "email", "aarav@example.com",
                                "phone", "+91-9876543210",
                                "password", "WildPass123"
                        ))))
                .andExpect(status().isConflict());

        // 3. Regular user cannot access admin endpoints
        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isForbidden());

        // 4. Fetch first destination and create Safari Booking with WILD15 offer
        MvcResult destRes = mockMvc.perform(get("/api/destinations")).andReturn();
        long destId = objectMapper.readTree(destRes.getResponse().getContentAsString()).get(0).get("id").asLong();
        String safariDate = LocalDate.now().plusDays(3).toString();

        MvcResult bookingRes = mockMvc.perform(post("/api/safari/bookings")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "destinationId", destId,
                                "safariDate", safariDate,
                                "timeSlot", "MORNING_06_00",
                                "visitorsCount", 2,
                                "offerCode", "WILD15",
                                "specialRequests", "Window seats"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookingCode", startsWith("WB-SAF-")))
                .andExpect(jsonPath("$.status").value("CONFIRMED"))
                .andExpect(jsonPath("$.offerCode").value("WILD15"))
                .andReturn();

        long bookingId = objectMapper.readTree(bookingRes.getResponse().getContentAsString()).get("id").asLong();

        // Cancel the booking
        mockMvc.perform(patch("/api/safari/bookings/" + bookingId + "/cancel")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        // 5. Integrated WildBite Cafe: add to cart, update quantity, apply CAFE10, place order, fetch invoice
        MvcResult menuRes = mockMvc.perform(get("/api/cafe/menu")).andReturn();
        long menuItemId = objectMapper.readTree(menuRes.getResponse().getContentAsString()).get(0).get("id").asLong();

        MvcResult cartRes = mockMvc.perform(post("/api/cart/items")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "menuItemId", menuItemId,
                                "quantity", 2
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(2))
                .andReturn();

        long cartItemId = objectMapper.readTree(cartRes.getResponse().getContentAsString())
                .get("items").get(0).get("cartItemId").asLong();

        mockMvc.perform(patch("/api/cart/items/" + cartItemId)
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("quantity", 3))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(3));

        MvcResult orderRes = mockMvc.perform(post("/api/cafe/orders")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "offerCode", "CAFE10",
                                "deliveryNotes", "Table 4"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.orderCode", startsWith("WB-CAF-")))
                .andExpect(jsonPath("$.offerCode").value("CAFE10"))
                .andReturn();

        long orderId = objectMapper.readTree(orderRes.getResponse().getContentAsString()).get("id").asLong();

        mockMvc.perform(get("/api/cafe/orders/" + orderId)
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items", hasSize(1)));

        // Cart should now be empty
        mockMvc.perform(get("/api/cart")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalQuantity").value(0));

        // 6. Emergency Alert submission & Admin login + resolution
        MvcResult alertRes = mockMvc.perform(post("/api/emergency-alerts")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "reporterName", "Aarav Explorer",
                                "reporterPhone", "+91-9876543210",
                                "locationDetails", "Gate 3 Watchtower",
                                "emergencyType", "VEHICLE_BREAKDOWN",
                                "severity", "HIGH",
                                "description", "Safari jeep flat tire near river crossing"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.alertCode", startsWith("WB-EMG-")))
                .andReturn();

        long alertId = objectMapper.readTree(alertRes.getResponse().getContentAsString()).get("id").asLong();

        // Admin login
        MvcResult adminLoginRes = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "email", "admin@wildbite.com",
                                "password", "TestAdminPass!123"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value("ROLE_ADMIN"))
                .andReturn();

        String adminToken = objectMapper.readTree(adminLoginRes.getResponse().getContentAsString()).get("token").asText();

        mockMvc.perform(get("/api/admin/stats")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalFoodOrders").value(1));

        mockMvc.perform(get("/api/admin/reports")
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(patch("/api/admin/emergency-alerts/" + alertId)
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "status", "RESOLVED",
                                "adminNotes", "Rescue jeep dispatched and assisted"
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RESOLVED"));

        // 7. Profile update and logout token revocation
        mockMvc.perform(put("/api/users/me")
                        .header("Authorization", "Bearer " + userToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "fullName", "Aarav S.",
                                "phone", "+91-9876543211",
                                "notificationsEnabled", true
                        ))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fullName").value("Aarav S."));

        mockMvc.perform(post("/api/auth/logout")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/users/me")
                        .header("Authorization", "Bearer " + userToken))
                .andExpect(status().isUnauthorized());
    }
}
