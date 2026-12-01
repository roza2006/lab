package com.medical.platform.schedule.application;

import com.medical.platform.identity.application.security.CurrentUser;
import com.medical.platform.schedule.domain.DoctorSchedule;
import com.medical.platform.schedule.domain.DoctorScheduleRepository;
import com.medical.platform.schedule.domain.ScheduleError;
import com.medical.platform.schedule.domain.ScheduleException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;

/**
 * 医生排班应用服务（R6 集成修复）。
 *
 * <p>医生只能查看和维护自己的排班；创建时校验星期、时间区间、号源数与时间重叠。
 * 排班是“展示 + 预约容量”的基础数据，暂不生成具体号源，也不与问诊创建强绑定；
 * 后续若要把“医生可接诊”作为发起问诊前置条件，可直接复用本服务。
 */
@Service
public class ScheduleAppService {

    private static final String ROLE_DOCTOR = "DOCTOR";
    private static final int MIN_SLOT = 1;
    private static final int MAX_SLOT = 100;

    private final DoctorScheduleRepository scheduleRepository;

    public ScheduleAppService(DoctorScheduleRepository scheduleRepository) {
        this.scheduleRepository = scheduleRepository;
    }

    public List<ScheduleView> list(CurrentUser user) {
        requireDoctor(user);
        return scheduleRepository.findByDoctorId(user.id()).stream()
                .sorted(Comparator.comparingInt(DoctorSchedule::getWeekday)
                        .thenComparing(DoctorSchedule::getStartTime))
                .map(ScheduleView::from)
                .toList();
    }

    @Transactional
    public ScheduleView create(CurrentUser user, ScheduleCreateCommand command) {
        requireDoctor(user);
        validate(command);

        List<DoctorSchedule> sameDay =
                scheduleRepository.findByDoctorIdAndWeekday(user.id(), command.weekday());
        DoctorSchedule candidate = DoctorSchedule.create(user.id(), command.weekday(),
                command.startTime(), command.endTime(), command.slotCount(), LocalDateTime.now());
        boolean conflict = sameDay.stream().anyMatch(candidate::overlaps);
        if (conflict) {
            throw new ScheduleException(ScheduleError.SCHEDULE_OVERLAP);
        }
        return ScheduleView.from(scheduleRepository.insert(candidate));
    }

    @Transactional
    public void delete(CurrentUser user, Long id) {
        requireDoctor(user);
        DoctorSchedule schedule = scheduleRepository.findById(id)
                .orElseThrow(() -> new ScheduleException(ScheduleError.SCHEDULE_NOT_FOUND));
        if (!schedule.getDoctorId().equals(user.id())) {
            throw new ScheduleException(ScheduleError.SCHEDULE_SCOPE_DENIED);
        }
        if (!scheduleRepository.deleteByIdAndDoctorId(id, user.id())) {
            throw new ScheduleException(ScheduleError.SCHEDULE_NOT_FOUND);
        }
    }

    private void validate(ScheduleCreateCommand command) {
        if (command.weekday() < 1 || command.weekday() > 7) {
            throw new ScheduleException(ScheduleError.SCHEDULE_WEEKDAY_INVALID);
        }
        if (command.startTime() == null || command.endTime() == null) {
            throw new ScheduleException(ScheduleError.SCHEDULE_TIME_INVALID);
        }
        if (!command.startTime().isBefore(command.endTime())) {
            throw new ScheduleException(ScheduleError.SCHEDULE_TIME_INVALID);
        }
        if (command.slotCount() < MIN_SLOT || command.slotCount() > MAX_SLOT) {
            throw new ScheduleException(ScheduleError.SCHEDULE_SLOT_INVALID);
        }
    }

    private void requireDoctor(CurrentUser user) {
        if (user == null || !ROLE_DOCTOR.equals(user.roleCode())) {
            throw new ScheduleException(ScheduleError.SCHEDULE_SCOPE_DENIED,
                    "只有医生可以维护排班");
        }
    }
}
