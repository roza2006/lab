package com.medical.platform.schedule.infrastructure.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.medical.platform.schedule.infrastructure.persistence.DoctorSchedulePO;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface DoctorScheduleMapper extends BaseMapper<DoctorSchedulePO> {
}
