package com.medical.platform.schedule.domain;

import java.util.List;
import java.util.Optional;

public interface DoctorScheduleRepository {

    List<DoctorSchedule> findByDoctorId(Long doctorId);

    List<DoctorSchedule> findByDoctorIdAndWeekday(Long doctorId, int weekday);

    Optional<DoctorSchedule> findById(Long id);

    DoctorSchedule insert(DoctorSchedule schedule);

    boolean deleteByIdAndDoctorId(Long id, Long doctorId);
}
