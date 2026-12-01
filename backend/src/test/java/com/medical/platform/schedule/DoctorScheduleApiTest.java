package com.medical.platform.schedule;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 医生排班接口测试（R6 集成修复 / 李梓语）。
 *
 * <p>覆盖：医生新增/查看/删除本人排班、同日时段重叠 409、时间非法 422、
 * 患者越权 403、医生删除他人排班 403。对应前端“我的排班”页面的增删查。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@DisplayName("医生排班：增删查、重叠与越权")
class DoctorScheduleApiTest {

    private static final String BASE = "/api/v1";
    private static final String SCHEDULES = BASE + "/doctor/schedules";
    private static final String PASSWORD = "Passw0rd!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void seedUsers() {
        jdbcTemplate.update("DELETE FROM doctor_schedule");
        jdbcTemplate.update("DELETE FROM sys_user");

        String hash = passwordEncoder.encode(PASSWORD);
        insertUser(1L, "doctor01", hash, "DOCTOR");
        insertUser(2L, "doctor02", hash, "DOCTOR");
        insertUser(3L, "patient01", hash, "PATIENT");
    }

    @Test
    @DisplayName("医生新增排班后可在列表中看到")
    void createAndListSchedule() throws Exception {
        createSchedule("doctor01", 1, "08:30:00", "12:00:00", 20)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.weekday").value(1))
                .andExpect(jsonPath("$.weekdayLabel").value("周一"))
                .andExpect(jsonPath("$.startTime").value("08:30:00"))
                .andExpect(jsonPath("$.slotCount").value(20));

        mockMvc.perform(get(SCHEDULES)
                        .header("Authorization", bearer("doctor01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].weekdayLabel").value("周一"));
    }

    @Test
    @DisplayName("同日时段重叠返回 409，首尾相接允许")
    void overlapIsRejectedButAdjacentIsAllowed() throws Exception {
        createSchedule("doctor01", 1, "08:30:00", "12:00:00", 20)
                .andExpect(status().isCreated());

        createSchedule("doctor01", 1, "11:00:00", "13:00:00", 20)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("SCHEDULE_OVERLAP"));

        createSchedule("doctor01", 1, "12:00:00", "15:00:00", 20)
                .andExpect(status().isCreated());
    }

    @Test
    @DisplayName("结束时间不晚于开始时间返回 422")
    void invalidTimeIsRejected() throws Exception {
        createSchedule("doctor01", 1, "12:00:00", "08:30:00", 20)
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.code").value("SCHEDULE_TIME_INVALID"));
    }

    @Test
    @DisplayName("患者不能维护排班")
    void patientCannotManageSchedule() throws Exception {
        mockMvc.perform(get(SCHEDULES)
                        .header("Authorization", bearer("patient01")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SCHEDULE_SCOPE_DENIED"));
    }

    @Test
    @DisplayName("医生不能删除他人排班，本人可删除")
    void onlyOwnerCanDelete() throws Exception {
        String id = createSchedule("doctor01", 2, "08:30:00", "12:00:00", 20)
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString(StandardCharsets.UTF_8)
                .replaceAll(".*\"id\":(\\d+).*", "$1");

        mockMvc.perform(delete(SCHEDULES + "/" + id)
                        .header("Authorization", bearer("doctor02")))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("SCHEDULE_SCOPE_DENIED"));

        mockMvc.perform(delete(SCHEDULES + "/" + id)
                        .header("Authorization", bearer("doctor01")))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(SCHEDULES)
                        .header("Authorization", bearer("doctor01")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }

    private org.springframework.test.web.servlet.ResultActions createSchedule(
            String username, int weekday, String start, String end, int slotCount) throws Exception {
        String body = objectMapper.writeValueAsString(Map.of(
                "weekday", weekday,
                "startTime", start,
                "endTime", end,
                "slotCount", slotCount));
        return mockMvc.perform(post(SCHEDULES)
                .header("Authorization", bearer(username))
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private String bearer(String username) throws Exception {
        MvcResult result = mockMvc.perform(post(BASE + "/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("username", username, "password", PASSWORD))))
                .andExpect(status().isOk())
                .andReturn();
        String token = objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8))
                .get("accessToken").asText();
        return "Bearer " + token;
    }

    private void insertUser(Long id, String username, String passwordHash, String roleCode) {
        jdbcTemplate.update(
                "INSERT INTO sys_user (id, username, password_hash, role_code, status) VALUES (?, ?, ?, ?, 1)",
                id, username, passwordHash, roleCode);
    }
}
