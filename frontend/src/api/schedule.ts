import { http } from './http'

export interface DoctorSchedule {
  id: number
  doctorId: number
  weekday: number
  weekdayLabel: string
  startTime: string
  endTime: string
  slotCount: number
  enabled: boolean
}

export interface SchedulePayload {
  weekday: number
  startTime: string
  endTime: string
  slotCount: number
}

/** 医生排班：`/api/v1/doctor/schedules`，见 docs/design/doctor-schedule.md。 */
export const scheduleApi = {
  list: () => http.get<DoctorSchedule[]>('/doctor/schedules'),
  create: (payload: SchedulePayload) => http.post<DoctorSchedule>('/doctor/schedules', payload),
  remove: (id: number) => http.delete<void>(`/doctor/schedules/${id}`),
}
