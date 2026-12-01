-- =============================================================================
-- V006__doctor_schedule.sql —— 医生排班（R6 集成修复）
-- -----------------------------------------------------------------------------
-- 医生在“我的排班”里维护每周可接诊时段与号源数。应用层校验同一天时段不重叠，
-- 数据库用唯一键（doctor_id, weekday, start_time）与 CHECK 约束兜底。
-- =============================================================================

SET NAMES utf8mb4;

CREATE TABLE doctor_schedule (
    id          BIGINT      NOT NULL AUTO_INCREMENT COMMENT '主键',
    doctor_id   BIGINT      NOT NULL                COMMENT '医生账号 ID（sys_user.id）',
    weekday     TINYINT     NOT NULL                COMMENT '星期：1=周一 … 7=周日',
    start_time  TIME        NOT NULL                COMMENT '开始时间',
    end_time    TIME        NOT NULL                COMMENT '结束时间',
    slot_count  INT         NOT NULL DEFAULT 20     COMMENT '号源数（1–100）',
    enabled     TINYINT     NOT NULL DEFAULT 1      COMMENT '是否启用：1 启用 0 停用',
    version     INT         NOT NULL DEFAULT 1      COMMENT '乐观锁版本',
    created_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) COMMENT '创建时间',
    updated_at  DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3) ON UPDATE CURRENT_TIMESTAMP(3) COMMENT '更新时间',
    PRIMARY KEY (id),
    UNIQUE KEY uk_schedule_doctor_start (doctor_id, weekday, start_time),
    KEY idx_schedule_doctor_weekday (doctor_id, weekday, start_time),
    CONSTRAINT fk_schedule_doctor FOREIGN KEY (doctor_id) REFERENCES sys_user (id),
    CONSTRAINT ck_schedule_weekday CHECK (weekday BETWEEN 1 AND 7),
    CONSTRAINT ck_schedule_time CHECK (start_time < end_time),
    CONSTRAINT ck_schedule_slot CHECK (slot_count BETWEEN 1 AND 100),
    CONSTRAINT ck_schedule_enabled CHECK (enabled IN (0, 1))
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_0900_ai_ci
  COMMENT = '医生排班表：按星期维护可接诊时段与号源数';
