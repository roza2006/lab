package com.medical.platform.schedule.infrastructure.persistence;

import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.medical.platform.schedule.domain.DoctorSchedule;
import com.medical.platform.schedule.domain.DoctorScheduleRepository;
import com.medical.platform.schedule.infrastructure.mapper.DoctorScheduleMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public class MyBatisDoctorScheduleRepository implements DoctorScheduleRepository {

    private final DoctorScheduleMapper mapper;

    public MyBatisDoctorScheduleRepository(DoctorScheduleMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public List<DoctorSchedule> findByDoctorId(Long doctorId) {
        return mapper.selectList(Wrappers.<DoctorSchedulePO>lambdaQuery()
                        .eq(DoctorSchedulePO::getDoctorId, doctorId)
                        .eq(DoctorSchedulePO::getEnabled, true))
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public List<DoctorSchedule> findByDoctorIdAndWeekday(Long doctorId, int weekday) {
        return mapper.selectList(Wrappers.<DoctorSchedulePO>lambdaQuery()
                        .eq(DoctorSchedulePO::getDoctorId, doctorId)
                        .eq(DoctorSchedulePO::getWeekday, weekday)
                        .eq(DoctorSchedulePO::getEnabled, true))
                .stream()
                .map(this::toDomain)
                .toList();
    }

    @Override
    public Optional<DoctorSchedule> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return Optional.ofNullable(mapper.selectById(id)).map(this::toDomain);
    }

    @Override
    public DoctorSchedule insert(DoctorSchedule schedule) {
        DoctorSchedulePO po = toPO(schedule);
        mapper.insert(po);
        return toDomain(po);
    }

    @Override
    public boolean deleteByIdAndDoctorId(Long id, Long doctorId) {
        int rows = mapper.delete(Wrappers.<DoctorSchedulePO>lambdaQuery()
                .eq(DoctorSchedulePO::getId, id)
                .eq(DoctorSchedulePO::getDoctorId, doctorId));
        return rows > 0;
    }

    private DoctorSchedulePO toPO(DoctorSchedule schedule) {
        DoctorSchedulePO po = new DoctorSchedulePO();
        po.setDoctorId(schedule.getDoctorId());
        po.setWeekday(schedule.getWeekday());
        po.setStartTime(schedule.getStartTime());
        po.setEndTime(schedule.getEndTime());
        po.setSlotCount(schedule.getSlotCount());
        po.setEnabled(schedule.isEnabled());
        po.setVersion(schedule.getVersion());
        po.setCreatedAt(schedule.getCreatedAt());
        po.setUpdatedAt(schedule.getUpdatedAt());
        return po;
    }

    private DoctorSchedule toDomain(DoctorSchedulePO po) {
        return new DoctorSchedule(
                po.getId(),
                po.getDoctorId(),
                po.getWeekday() == null ? 0 : po.getWeekday(),
                po.getStartTime(),
                po.getEndTime(),
                po.getSlotCount() == null ? 0 : po.getSlotCount(),
                po.getEnabled() == null || po.getEnabled(),
                po.getVersion() == null ? 1 : po.getVersion(),
                po.getCreatedAt(),
                po.getUpdatedAt());
    }
}
