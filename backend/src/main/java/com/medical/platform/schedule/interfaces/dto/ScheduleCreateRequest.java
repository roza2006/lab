package com.medical.platform.schedule.interfaces.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalTime;

/**
 * 新增排班请求，对应 {@code frontend/src/api/schedule.ts} 与 OpenAPI 的
 * {@code DoctorScheduleCreateRequest}。星期 1=周一，7=周日。
 */
public record ScheduleCreateRequest(
        @NotNull(message = "星期不能为空")
        @Min(value = 1, message = "星期必须在 1 到 7 之间")
        @Max(value = 7, message = "星期必须在 1 到 7 之间")
        Integer weekday,

        @NotNull(message = "开始时间不能为空")
        LocalTime startTime,

        @NotNull(message = "结束时间不能为空")
        LocalTime endTime,

        @NotNull(message = "号源数不能为空")
        @Min(value = 1, message = "号源数必须在 1 到 100 之间")
        @Max(value = 100, message = "号源数必须在 1 到 100 之间")
        Integer slotCount) {
}
