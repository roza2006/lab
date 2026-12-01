# 医生排班模块设计与问题修复说明

| 项目 | 内容 |
|---|---|
| 版本 | v1.0 |
| 日期 | 2026-12-01 |
| 负责人 | 李梓语（问诊域 / 处方域） |
| 关联用例 | UC-D08 维护接诊排班 |
| 关联提交 | `feat(schedule): add doctor schedule API and page [R6][李梓语]` |
| 关联文档 | `docs/security/r6-hardening.md`、`docs/test/acceptance.md`、`docs/demo/local-network-test.md` |

## 1 问题现象与结论

现象：医生登录后进入“我的排班”，点击“新增时段”填写周一 08:30–12:00、号源数 20，点击“保存”后页面提示 **Not Found**，列表仍只有旧的 2 个时段。

排查结论：

1. **当前 main 没有排班模块**。`frontend/src/router` 只有 4 个医生页面（待接诊队列、接诊、开方、历史问诊），没有 `/doctor/schedule`；后端也没有任何 `schedule` 包或表。
2. 截图中的页面来自一份**比仓库更新的前端构建**：它有“我的排班”菜单和弹窗，但调用 `/api/v1/doctor/schedules` 时后端没有对应 Controller，Spring 返回 404，前端把 ProblemDetail 的标题显示成“Not Found”。
3. 只改前端文案不能解决：缺的是“表 + 接口 + 页面 + 测试”整条链路。因此本轮把排班作为 R6 集成修复补齐，并同时修正前端错误提示只读 `message`、忽略后端 `detail` 的问题。

## 2 数据模型

新增 `doctor_schedule` 表（`database/migrations/V006__doctor_schedule.sql`）：

| 字段 | 类型 | 说明 |
|---|---|---|
| `id` | BIGINT | 主键，自增 |
| `doctor_id` | BIGINT | 医生账号 ID，关联 `sys_user.id` |
| `weekday` | TINYINT | 1=周一 … 7=周日，与 `DayOfWeek#getValue()` 一致 |
| `start_time` / `end_time` | TIME | 时段起止，必须 `start < end` |
| `slot_count` | INT | 号源数，1–100 |
| `enabled` | TINYINT | 是否启用，默认 1 |
| `version` | INT | 乐观锁版本，默认 1 |
| `created_at` / `updated_at` | DATETIME(3) | 审计时间 |

约束：

- 唯一键 `(doctor_id, weekday, start_time)` 防止同一医生重复添加同一开始时间；
- `CHECK` 校验星期、时间区间、号源数与启用位；
- 应用层再做一次“同日时段不重叠”校验，首尾相接（08:30–12:00 与 12:00–15:00）允许。

## 3 后端接口

| 方法 | 路径 | 说明 | 成功 | 主要错误 |
|---|---|---|---|---|
| GET | `/api/v1/doctor/schedules` | 查看本人排班，按星期和开始时间排序 | 200 数组 | 403 `SCHEDULE_SCOPE_DENIED` |
| POST | `/api/v1/doctor/schedules` | 新增时段 | 201 | 422 `SCHEDULE_TIME_INVALID` / `SCHEDULE_SLOT_INVALID`；409 `SCHEDULE_OVERLAP` |
| DELETE | `/api/v1/doctor/schedules/{id}` | 删除本人时段 | 204 | 404 `SCHEDULE_NOT_FOUND`；403 `SCHEDULE_SCOPE_DENIED` |

同时兼容 `/api/v1/doctors/me/schedules` 前缀，便于演示前端复用。请求体：

```json
{
  "weekday": 1,
  "startTime": "08:30:00",
  "endTime": "12:00:00",
  "slotCount": 20
}
```

响应在请求字段基础上补充 `id`、`doctorId`、`weekdayLabel`（周一…周日）与 `enabled`。错误体沿用 ProblemDetail：`{ "status": 409, "detail": "该时段与已有排班重叠", "code": "SCHEDULE_OVERLAP" }`。

## 4 前端实现

- 路由：`/doctor/schedule`，`meta.roles = ['DOCTOR']`，`meta.useCase = 'UC-D08'`；
- 菜单：医生端新增“我的排班”；
- 页面：`frontend/src/views/doctor/DoctorScheduleView.vue`，表格展示星期/开始/结束/号源数，弹窗新增，删除二次确认；
- API：`frontend/src/api/schedule.ts`；
- 错误提示：`http.ts` 的 `messageOf` 增加对 ProblemDetail `detail` 的读取，避免所有 4xx 都退化成“请求失败（HTTP 4xx）”；
- mock：`frontend/mock/server.mjs` 增加排班 GET/POST/DELETE，未启后端时也能演示。

## 5 验证

| 验证项 | 命令/方式 | 结果 |
|---|---|---|
| 后端接口测试 | `mvn -B -ntp -Dtest=DoctorScheduleApiTest test` | 5 例通过：新增/列表、重叠 409、首尾相接、非法时间 422、患者 403、删除越权 403 |
| 后端全量回归 | `mvn -B -ntp test` | 待本轮合并前执行，记录在 `docs/test/test-report.md` |
| 前端类型检查与构建 | `npm run build`（`vue-tsc -b && vite build`） | 通过，产物包含 `DoctorScheduleView-*.js` |
| 手工路径 | 医生登录 → 我的排班 → 新增时段 → 刷新 → 删除 | 目标行为：保存后列表出现新时段，不再出现 Not Found |

## 6 部署与升级

1. 新库：按 V002 → V006 顺序执行迁移，再导入 `seed.sql`；
2. 已有库：只执行 `V006__doctor_schedule.sql`，`seed.sql` 中的两条排班仅在空库导入；
3. 回滚：`DROP TABLE doctor_schedule`（无其他表依赖），回滚代码即可；
4. `docker-compose` 初始化目录已包含 `migrations/`，重建 MySQL 数据卷后自动生效。

## 7 协作与责任

| 成员 | 本轮职责 |
|---|---|
| 刘飞燕 | 认证上下文与前端错误提示约定；回归审查 |
| 李梓语 | 排班表、后端接口、前端页面、测试与本文档 |
| 代香晰 | 页面视觉与演示流程衔接 |
| 郝佳鑫 | 验收用例补充与回归统计 |
| 魏宇佳 | V006 迁移、seed 与部署说明 |
| 班国勇 | 发布说明与答辩材料同步 |

## 8 AI 使用与人工确认

AI 助手完成排班模块初稿、接口与页面代码、测试骨架；人工确认：表字段与命名、同日重叠边界、角色与归属校验、404 根因表述、迁移与回滚步骤。记录见 `docs/ai-usage.md`。所有演示数据为虚构。
