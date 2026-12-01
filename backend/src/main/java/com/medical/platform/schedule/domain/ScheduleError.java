package com.medical.platform.schedule.domain;

/**
 * 医生排班错误码，与 {@code docs/design/api-contract.md} 和
 * {@code docs/design/doctor-schedule.md} 保持一致。
 */
public enum ScheduleError {

    SCHEDULE_NOT_FOUND("SCHEDULE_NOT_FOUND", 404, "排班时段不存在"),
    SCHEDULE_SCOPE_DENIED("SCHEDULE_SCOPE_DENIED", 403, "只能维护本人的排班"),
    SCHEDULE_TIME_INVALID("SCHEDULE_TIME_INVALID", 422, "结束时间必须晚于开始时间"),
    SCHEDULE_WEEKDAY_INVALID("SCHEDULE_WEEKDAY_INVALID", 422, "星期必须在 1（周一）到 7（周日）之间"),
    SCHEDULE_SLOT_INVALID("SCHEDULE_SLOT_INVALID", 422, "号源数必须在 1 到 100 之间"),
    SCHEDULE_OVERLAP("SCHEDULE_OVERLAP", 409, "该时段与已有排班重叠"),
    SCHEDULE_VALIDATION_FAILED("SCHEDULE_VALIDATION_FAILED", 422, "排班参数校验失败"),
    BAD_REQUEST("BAD_REQUEST", 400, "请求参数不合法");

    private final String code;
    private final int httpStatus;
    private final String defaultMessage;

    ScheduleError(String code, int httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public String code() {
        return code;
    }

    public int httpStatus() {
        return httpStatus;
    }

    public String defaultMessage() {
        return defaultMessage;
    }
}
