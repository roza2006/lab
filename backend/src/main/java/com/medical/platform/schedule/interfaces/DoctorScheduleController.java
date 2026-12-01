package com.medical.platform.schedule.interfaces;

import com.medical.platform.identity.application.security.CurrentUser;
import com.medical.platform.schedule.application.ScheduleAppService;
import com.medical.platform.schedule.application.ScheduleCreateCommand;
import com.medical.platform.schedule.application.ScheduleView;
import com.medical.platform.schedule.interfaces.dto.ScheduleCreateRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 医生排班接口（R6 集成修复）。
 *
 * <p>同时接受 {@code /api/v1/doctor/schedules} 与 {@code /api/v1/doctors/me/schedules}
 * 两个前缀，兼容演示前端的两种写法；角色与归属校验统一在 {@link ScheduleAppService}。
 */
@RestController
@RequestMapping({"/api/v1/doctor/schedules", "/api/v1/doctors/me/schedules"})
public class DoctorScheduleController {

    private final ScheduleAppService scheduleAppService;

    public DoctorScheduleController(ScheduleAppService scheduleAppService) {
        this.scheduleAppService = scheduleAppService;
    }

    @GetMapping
    public List<ScheduleView> list(@AuthenticationPrincipal CurrentUser currentUser) {
        return scheduleAppService.list(currentUser);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ScheduleView create(@AuthenticationPrincipal CurrentUser currentUser,
                               @Valid @RequestBody ScheduleCreateRequest request) {
        return scheduleAppService.create(currentUser, new ScheduleCreateCommand(
                request.weekday(), request.startTime(), request.endTime(), request.slotCount()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@AuthenticationPrincipal CurrentUser currentUser, @PathVariable Long id) {
        scheduleAppService.delete(currentUser, id);
    }
}
