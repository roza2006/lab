package com.medical.platform.schedule.domain;

public class ScheduleException extends RuntimeException {

    private final ScheduleError error;

    public ScheduleException(ScheduleError error) {
        this(error, error.defaultMessage());
    }

    public ScheduleException(ScheduleError error, String message) {
        super(message);
        this.error = error;
    }

    public ScheduleError error() {
        return error;
    }
}
