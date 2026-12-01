package com.medical.platform.schedule.application;

import java.time.LocalTime;

public record ScheduleCreateCommand(
        int weekday,
        LocalTime startTime,
        LocalTime endTime,
        int slotCount) {
}
