package com.medical.platform.schedule.application;

import com.medical.platform.schedule.domain.DoctorSchedule;

import java.time.format.DateTimeFormatter;

/**
 * 排班视图，字段与前端 {@code frontend/src/api/schedule.ts} 对齐。
 */
public record ScheduleView(
        Long id,
        Long doctorId,
        int weekday,
        String weekdayLabel,
        String startTime,
        String endTime,
        int slotCount,
        boolean enabled) {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    public static ScheduleView from(DoctorSchedule schedule) {
        return new ScheduleView(
                schedule.getId(),
                schedule.getDoctorId(),
                schedule.getWeekday(),
                schedule.weekdayLabel(),
                schedule.getStartTime().format(TIME_FORMAT),
                schedule.getEndTime().format(TIME_FORMAT),
                schedule.getSlotCount(),
                schedule.isEnabled());
    }
}
