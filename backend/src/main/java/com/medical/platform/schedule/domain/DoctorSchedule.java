package com.medical.platform.schedule.domain;

import java.time.LocalDateTime;
import java.time.LocalTime;

/**
 * 医生排班时段。weekday 使用 1=周一 … 7=周日，与 {@code java.time.DayOfWeek#getValue()} 一致。
 *
 * <p>不变量：开始时间早于结束时间、号源数 1–100；同一医生同一天的时段不能重叠。
 * 这些约束在应用服务落库前校验，数据库再用 CHECK 约束兜底。
 */
public class DoctorSchedule {

    private final Long id;
    private final Long doctorId;
    private final int weekday;
    private final LocalTime startTime;
    private final LocalTime endTime;
    private final int slotCount;
    private final boolean enabled;
    private final int version;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;

    public DoctorSchedule(Long id,
                          Long doctorId,
                          int weekday,
                          LocalTime startTime,
                          LocalTime endTime,
                          int slotCount,
                          boolean enabled,
                          int version,
                          LocalDateTime createdAt,
                          LocalDateTime updatedAt) {
        this.id = id;
        this.doctorId = doctorId;
        this.weekday = weekday;
        this.startTime = startTime;
        this.endTime = endTime;
        this.slotCount = slotCount;
        this.enabled = enabled;
        this.version = version;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public static DoctorSchedule create(Long doctorId,
                                        int weekday,
                                        LocalTime startTime,
                                        LocalTime endTime,
                                        int slotCount,
                                        LocalDateTime now) {
        return new DoctorSchedule(null, doctorId, weekday, startTime, endTime,
                slotCount, true, 1, now, now);
    }

    /** 同一天且时间区间相交才算冲突；首尾相接（08:30–12:00 与 12:00–15:00）允许。 */
    public boolean overlaps(DoctorSchedule other) {
        if (other == null || weekday != other.weekday) {
            return false;
        }
        return startTime.isBefore(other.endTime) && other.startTime.isBefore(endTime);
    }

    public String weekdayLabel() {
        return switch (weekday) {
            case 1 -> "周一";
            case 2 -> "周二";
            case 3 -> "周三";
            case 4 -> "周四";
            case 5 -> "周五";
            case 6 -> "周六";
            case 7 -> "周日";
            default -> "未知";
        };
    }

    public Long getId() {
        return id;
    }

    public Long getDoctorId() {
        return doctorId;
    }

    public int getWeekday() {
        return weekday;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public int getSlotCount() {
        return slotCount;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public int getVersion() {
        return version;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
