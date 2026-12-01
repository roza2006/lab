# frontend —— 四端前端骨架（R2-C）

患者、医生、药师、管理员四端共用一套 Vue 3 工程，按角色拆分路由、菜单与页面骨架；业务接口在 R3–R5 接入。

## 1. 技术栈

- Vue 3（`<script setup>` + TypeScript）、Vue Router 4、Pinia 3
- Element Plus 2、Vite 6
- 目录约定见 `docs/README.md` 与 `COMMIT_PLAN.md`：`src/router`、`src/views/<角色>/`

## 2. 本地运行

```bash
cd frontend
pnpm install
pnpm dev          # 本机 http://localhost:5173；局域网看 Network 地址
pnpm build        # 类型检查 + 生产构建，产物在 dist/
```

开发服务器把 `/api` 代理到 `http://127.0.0.1:8080`（Spring Boot）；如后端端口不同，改 `vite.config.ts` 的 `server.proxy` 或设 `VITE_PROXY_TARGET`。
接口前缀可用环境变量 `VITE_API_BASE_URL` 覆盖，默认 `/api/v1`。

`server.host` 已设为 `0.0.0.0`，同一局域网的电脑可以用 `http://<主机IP>:5173` 访问；MySQL、Redis、后端不需要暴露。完整步骤见 `docs/demo/local-network-test.md`。

### 没有后端时：本地 mock

```bash
# 终端 1：启动零依赖 mock（前端/mock/server.mjs，端口 8080）
pnpm mock

# 终端 2：正常启动前端
pnpm dev
```

mock 账号：`patient` / `doctor` / `pharmacist` / `admin`，密码均为 `123456`；已内置一条进行中会话与若干消息，方便直接演示 R3 患者流程。

## 3. 角色与路由

| 角色 | 代码 | 默认落地页 | 页面数 |
|---|---|---|---|
| 患者 | `PATIENT` | `/patient/home` | 7 |
| 医生 | `DOCTOR` | `/doctor/queue` | 5 |
| 药师 | `PHARMACIST` | `/pharmacist/reviews` | 3 |
| 管理员 | `ADMIN` | `/admin/users` | 4 |

页面与用例（`docs/requirements/use-cases.md`）的对应关系写在路由 `meta.useCase` 中，页面顶部同步展示，便于评审时对照。

```text
/patient/home                        患者首页            UC-P03
/patient/consultations/new           发起图文问诊        UC-P03
/patient/consultations               我的问诊            UC-P05
/patient/consultations/:id           问诊会话            UC-P04
/patient/prescriptions               我的处方            UC-P06
/patient/prescriptions/:id           处方详情与追踪      UC-P06
/patient/profile                     个人中心与授权      UC-P07
/doctor/queue                        待接诊队列          UC-D01
/doctor/consultations/:id            接诊与病历          UC-D02
/doctor/consultations/:id/prescription  开方工作台       UC-D04
/doctor/history                      历史问诊            UC-D07
/doctor/schedule                     我的排班            UC-D08
/pharmacist/reviews                  待审处方            UC-H01
/pharmacist/reviews/:id              处方审核            UC-H02
/pharmacist/dispense                 药房工作台          UC-H05
/admin/users                         账号与角色          UC-A01
/admin/permissions                   权限策略            UC-A02
/admin/drugs                         药品目录            UC-A03
/admin/audits                        审计与统计          UC-A04
```

## 4. 路由守卫与登录态

- `src/router/index.ts`：`beforeEach` 校验登录态与 `meta.roles`，未登录跳 `/login?redirect=...`，越权跳 `/403`；
- `src/stores/auth.ts`：调用真实接口 `POST /api/v1/auth/login`，保存 `accessToken` 与 `{id, username, roleCode}`，按 `roleCode` 映射前端角色（`PHARMACY` 暂复用药师端）；
- `src/api/http.ts`：兼容统一信封 `ApiResult` 与后端当前的裸对象响应，注入 `Authorization`，401 时触发 `mp:unauthorized` 事件，由 `main.ts` 清理登录态并回登录页。

## 5. R3 患者端流程

| 页面 | 路由 | 用例 | 说明 |
|---|---|---|---|
| 患者首页 | `/patient/home` | UC-P03 | 进行中/待接诊统计 + 最近问诊，快捷发起 |
| 发起问诊 | `/patient/consultations/new` | UC-P03 | 科室 + 复诊疾病 + 主诉（≥ 5 字），提交后进入会话 |
| 我的问诊 | `/patient/consultations` | UC-P05 | 状态筛选、会话列表、进入会话 |
| 问诊会话 | `/patient/consultations/:id` | UC-P04 | 消息轮询（3 秒）、发送（`Idempotency-Key`）、结束问诊 |

接口已对齐 `docs/design/api-contract.md` v1.0（李梓语）与 `openapi.yaml`，收敛在 `src/api/consultation.ts`：

```text
POST /api/v1/consultations               创建会话（201，返回 Consultation）
GET  /api/v1/consultations               我的会话列表（分页 PageResponse）
GET  /api/v1/consultations/{id}          会话详情
GET  /api/v1/consultations/{id}/messages 消息列表（分页）
POST /api/v1/consultations/{id}/messages 发送消息（201，可选 Idempotency-Key）
POST /api/v1/consultations/{id}/end      结束会话
```

字段以契约为准：`department`（字符串）、`diseaseName`、`chiefComplaint`、`status`（`WAITING/IN_PROGRESS/ENDED/ARCHIVED`）、消息 `contentType`（`TEXT/IMAGE`）。

## 6. R4 处方与审核

| 页面 | 路由 | 用例 | 说明 |
|---|---|---|---|
| 开方工作台 | `/doctor/consultations/:id/prescription` | UC-D04 / UC-D05 | 诊断 + 药品明细（≤5 条）+ 保存草稿 / 提交审核 / 撤销 |
| 待审处方 | `/pharmacist/reviews` | UC-H01 | 药师待审队列，按提交时间倒序 |
| 处方审核 | `/pharmacist/reviews/:id` | UC-H02 / UC-H03 / UC-H04 | 核对明细与金额，通过签名或驳回（≥10 字），查看审核记录 |

接口收敛在 `src/api/prescription.ts`：

```text
POST /api/v1/consultations/{id}/prescriptions   医生开方（DRAFT，201）
PUT  /api/v1/prescriptions/{id}                 修改草稿/驳回态
POST /api/v1/prescriptions/{id}/submit          提交审核
POST /api/v1/prescriptions/{id}/cancel          撤销
GET  /api/v1/prescriptions                      列表（分页，按角色过滤）
GET  /api/v1/prescriptions/{id}                 详情
GET  /api/v1/prescriptions/review-queue         药师待审队列
GET  /api/v1/prescriptions/{id}/reviews         审核记录
POST /api/v1/prescriptions/{id}/reviews/approve 审核通过
POST /api/v1/prescriptions/{id}/reviews/reject  驳回
```

> 药品目录（`DRUG_CATALOG`）暂为前端演示数据，待 R4 目录服务/接口就绪后替换；审核接口由 R4-B 实现，mock 已先行支持。

## 7. R5 流转与核销

| 页面 | 路由 | 用例 | 说明 |
|---|---|---|---|
| 药房工作台 | `/pharmacist/dispense` | UC-H05 / UC-F01 / UC-F02 | 待接方 / 待核销 / 已核销分栏；接方、拒接、核验身份后核销（强制幂等键） |
| 我的处方 | `/patient/prescriptions` | UC-P06 | 处方列表与状态筛选 |
| 处方详情与追踪 | `/patient/prescriptions/:id` | UC-P06 | 药品明细、金额与流转/核销时间线 |

接口收敛在 `src/api/circulation.ts`（契约尚未定义流转端点，先按《代码实现方案》§5 收敛）：

```text
GET  /api/v1/circulations                流转单列表（药房 / 患者按归属过滤）
POST /api/v1/circulations/{id}/accept    药房接方
POST /api/v1/circulations/{id}/reject    药房拒接（必填原因）
POST /api/v1/circulations/{id}/redeem    核销（Idempotency-Key 必带；批号 + 取药凭证）
GET  /api/v1/prescriptions/{id}/trace    处方全链路追踪
```

> 核销重复提交时：同一幂等键返回首次结果，不同幂等键返回 409 `RX_ALREADY_REDEEMED`；流转/核销接口由 R5-B 实现，mock 已先行支持。

## 8. 页面骨架约定

尚未进入实现轮次的页面（管理端、药房发药后续扩展等）仍通过 `src/components/PageStub.vue` 渲染“标题 + 用例编号 + 目标说明 + 计划区域”，评审时可直接对照用例。实现时替换对应 `views/<角色>/*.vue` 即可，路由与菜单无需改动。

## 9. 边界

- 本目录只放前端代码；接口契约由 B 在 `docs/design/api-contract.md` 维护；
- 不提交 `node_modules/`、`dist/`、`.env*`（已在根 `.gitignore` 中忽略）；
- 演示数据均为虚构，不得录入真实患者信息。
