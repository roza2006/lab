<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'

import { scheduleApi, type DoctorSchedule, type SchedulePayload } from '@/api/schedule'

const WEEKDAYS = [
  { value: 1, label: '周一' },
  { value: 2, label: '周二' },
  { value: 3, label: '周三' },
  { value: 4, label: '周四' },
  { value: 5, label: '周五' },
  { value: 6, label: '周六' },
  { value: 7, label: '周日' },
]

const TIME_PATTERN = /^([01]\d|2[0-3]):[0-5]\d:[0-5]\d$/

const rows = ref<DoctorSchedule[]>([])
const loading = ref(false)
const dialogVisible = ref(false)
const saving = ref(false)

const form = reactive<SchedulePayload>({
  weekday: 1,
  startTime: '08:30:00',
  endTime: '12:00:00',
  slotCount: 20,
})

async function load() {
  loading.value = true
  try {
    rows.value = await scheduleApi.list()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '排班加载失败')
  } finally {
    loading.value = false
  }
}

function openCreate() {
  form.weekday = 1
  form.startTime = '08:30:00'
  form.endTime = '12:00:00'
  form.slotCount = 20
  dialogVisible.value = true
}

function toMinutes(value: string): number {
  const [hour, minute] = value.split(':').map(Number)
  return hour * 60 + minute
}

function validate(): string | null {
  if (!TIME_PATTERN.test(form.startTime) || !TIME_PATTERN.test(form.endTime)) {
    return '时间格式应为 HH:mm:ss，例如 08:30:00'
  }
  if (toMinutes(form.startTime) >= toMinutes(form.endTime)) {
    return '结束时间必须晚于开始时间'
  }
  if (form.slotCount < 1 || form.slotCount > 100) {
    return '号源数必须在 1 到 100 之间'
  }
  return null
}

async function save() {
  const problem = validate()
  if (problem) {
    ElMessage.warning(problem)
    return
  }
  saving.value = true
  try {
    await scheduleApi.create({ ...form })
    ElMessage.success('排班已保存')
    dialogVisible.value = false
    await load()
  } catch (error) {
    ElMessage.error(error instanceof Error ? error.message : '保存失败，请稍后重试')
  } finally {
    saving.value = false
  }
}

async function remove(row: DoctorSchedule) {
  try {
    await ElMessageBox.confirm(
      `确定删除 ${row.weekdayLabel} ${row.startTime.slice(0, 5)} 的排班吗？`,
      '删除排班',
      { type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消' },
    )
    await scheduleApi.remove(row.id)
    ElMessage.success('已删除')
    await load()
  } catch (error) {
    if (error === 'cancel' || error === 'close') {
      return
    }
    ElMessage.error(error instanceof Error ? error.message : '删除失败，请稍后重试')
  }
}

onMounted(load)
</script>

<template>
  <section class="schedule">
    <header class="schedule__header">
      <div>
        <h2 class="schedule__title">我的排班</h2>
        <p class="schedule__subtitle">{{ rows.length }} 个时段</p>
      </div>
      <div class="schedule__actions">
        <el-button :loading="loading" @click="load">刷新</el-button>
        <el-button type="primary" @click="openCreate">新增时段</el-button>
      </div>
    </header>

    <el-card shadow="never">
      <el-table v-loading="loading" :data="rows" empty-text="还没有排班，点击右上角新增时段">
        <el-table-column prop="weekdayLabel" label="星期" width="120" />
        <el-table-column label="开始" width="120">
          <template #default="{ row }">{{ row.startTime.slice(0, 5) }}</template>
        </el-table-column>
        <el-table-column label="结束" width="120">
          <template #default="{ row }">{{ row.endTime.slice(0, 5) }}</template>
        </el-table-column>
        <el-table-column prop="slotCount" label="号源数" width="120" />
        <el-table-column label="操作" min-width="100">
          <template #default="{ row }">
            <el-button link type="danger" @click="remove(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="dialogVisible" title="新增排班" width="460px" destroy-on-close>
      <el-form label-width="90px" label-position="top">
        <el-form-item label="星期">
          <el-select v-model="form.weekday" style="width: 100%">
            <el-option v-for="day in WEEKDAYS" :key="day.value" :label="day.label" :value="day.value" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-input v-model="form.startTime" placeholder="HH:mm:ss，例如 08:30:00" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-input v-model="form.endTime" placeholder="HH:mm:ss，例如 12:00:00" />
        </el-form-item>
        <el-form-item label="号源数">
          <el-input-number v-model="form.slotCount" :min="1" :max="100" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<style scoped>
.schedule {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.schedule__header {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
}

.schedule__title {
  margin: 0;
  font-size: 24px;
  color: var(--mp-color-primary);
}

.schedule__subtitle {
  margin: 4px 0 0;
  color: var(--mp-text-secondary);
}

.schedule__actions {
  display: flex;
  gap: 8px;
}
</style>
