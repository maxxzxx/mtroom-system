<template>
  <div class="calendar-page">
    <div class="calendar-shell">
      <div class="toolbar">
        <div class="title-wrap">
          <h3>会议日历</h3>
          <p>按周查看会议室预约安排</p>
        </div>
        <div class="week-selector">
          <button class="btn ghost" @click="previousWeek">上一周</button>
          <span class="week-range">{{ weekRange }}</span>
          <button class="btn ghost" @click="nextWeek">下一周</button>
          <button class="btn primary" @click="goToday">今天</button>
        </div>
      </div>

      <div class="calendar-container" v-if="!loading">
        <table class="calendar-table">
          <thead>
            <tr>
              <th class="room-header">会议室</th>
              <th v-for="day in weekDays" :key="day.date" :class="{ today: day.isToday }">
                <div class="day-header">
                  <div class="day-name">{{ day.dayName }}</div>
                  <div class="day-date">{{ day.displayDate }}</div>
                </div>
              </th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="room in calendarData" :key="room.roomId">
              <td class="room-cell">
                <div class="room-info">
                  <div class="room-name">{{ room.roomName }}</div>
                  <div class="room-detail">{{ room.building }}{{ room.building?.toString().endsWith('栋') ? '' : '栋' }}-{{ room.roomNo }}</div>
                </div>
              </td>
              <td v-for="day in weekDays" :key="day.date" :class="{ 'today-cell': day.isToday }">
                <div class="day-events">
                  <div
                    v-for="event in getEventsForDay(room.events, day.date)"
                    :key="event.id"
                    :class="['event-item', getEventClass(event.status)]"
                    @click="showEventDetail(event)"
                  >
                    <div class="event-time">{{ event.startTime.substring(0, 5) }}-{{ event.endTime.substring(0, 5) }}</div>
                    <div class="event-topic">{{ event.topic }}</div>
                    <div class="event-applicant">{{ event.applicantName }}</div>
                  </div>
                </div>
              </td>
            </tr>
            <tr v-if="calendarData.length === 0">
              <td :colspan="8" class="empty-cell">本周暂无预约记录</td>
            </tr>
          </tbody>
        </table>
      </div>
      <div v-else class="loading-wrap">正在加载日历数据...</div>
    </div>

    <div v-if="detailVisible" class="modal-mask" @click.self="closeDetail">
      <div class="modal-panel">
        <div class="modal-header">
          <h4>预约详情</h4>
          <button class="modal-close" @click="closeDetail">×</button>
        </div>
        <div v-if="selectedEvent" class="detail-list">
          <div class="detail-item"><span>预约单号</span><strong>{{ selectedEvent.bookingNo }}</strong></div>
          <div class="detail-item"><span>会议主题</span><strong>{{ selectedEvent.topic }}</strong></div>
          <div class="detail-item"><span>申请人</span><strong>{{ selectedEvent.applicantName }}</strong></div>
          <div class="detail-item"><span>预约日期</span><strong>{{ selectedEvent.bookingDate }}</strong></div>
          <div class="detail-item"><span>时间段</span><strong>{{ selectedEvent.startTime }} - {{ selectedEvent.endTime }}</strong></div>
          <div class="detail-item"><span>参会人数</span><strong>{{ selectedEvent.attendeeCount }} 人</strong></div>
          <div class="detail-item">
            <span>状态</span>
            <strong :class="['status-pill', selectedEvent.status === 'APPROVED' ? 'ok' : 'pending']">
              {{ selectedEvent.status === 'APPROVED' ? '已通过' : '待审批' }}
            </strong>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { reservationApi } from '@/api'

const calendarData = ref([])
const currentWeekStart = ref(new Date())
const detailVisible = ref(false)
const selectedEvent = ref(null)
const loading = ref(false)

// 获取本周一的日期
const getMonday = (date) => {
  const d = new Date(date)
  const day = d.getDay()
  const diff = d.getDate() - day + (day === 0 ? -6 : 1)
  return new Date(d.setDate(diff))
}

// 格式化日期为 YYYY-MM-DD
const formatDate = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}

// 获取周日期范围
const weekDays = computed(() => {
  const monday = getMonday(currentWeekStart.value)
  const days = []
  const dayNames = ['周一', '周二', '周三', '周四', '周五', '周六', '周日']
  const today = formatDate(new Date())
  
  for (let i = 0; i < 7; i++) {
    const date = new Date(monday)
    date.setDate(monday.getDate() + i)
    const dateStr = formatDate(date)
    days.push({
      date: dateStr,
      dayName: dayNames[i],
      displayDate: `${date.getMonth() + 1}/${date.getDate()}`,
      isToday: dateStr === today
    })
  }
  return days
})

const weekRange = computed(() => {
  if (weekDays.value.length === 0) return ''
  const start = weekDays.value[0].date
  const end = weekDays.value[6].date
  return `${start} ~ ${end}`
})

// 加载日历数据
const loadCalendarData = async () => {
  loading.value = true
  try {
    const startDate = weekDays.value[0].date
    const endDate = weekDays.value[6].date
    calendarData.value = await reservationApi.getCalendar(startDate, endDate)
  } catch (error) {
    console.error(error)
    calendarData.value = []
  } finally {
    loading.value = false
  }
}

// 获取指定日期的活动
const getEventsForDay = (events, date) => {
  return events.filter(event => event.bookingDate === date)
}

// 获取事件样式类
const getEventClass = (status) => {
  return status === 'APPROVED' ? 'event-approved' : 'event-pending'
}

// 显示事件详情
const showEventDetail = (event) => {
  selectedEvent.value = event
  detailVisible.value = true
}

const closeDetail = () => {
  detailVisible.value = false
}

// 导航到上一周
const previousWeek = () => {
  const date = new Date(currentWeekStart.value)
  date.setDate(date.getDate() - 7)
  currentWeekStart.value = date
  loadCalendarData()
}

// 导航到下一周
const nextWeek = () => {
  const date = new Date(currentWeekStart.value)
  date.setDate(date.getDate() + 7)
  currentWeekStart.value = date
  loadCalendarData()
}

// 回到本周
const goToday = () => {
  currentWeekStart.value = new Date()
  loadCalendarData()
}

onMounted(() => {
  currentWeekStart.value = getMonday(new Date())
  loadCalendarData()
})
</script>

<style scoped>
.calendar-page {
  display: flex;
  flex-direction: column;
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
}

.calendar-shell {
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 14px;
  padding: 16px;
}

.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 16px;
  margin-bottom: 14px;
}

.title-wrap h3 {
      font-size: 26px;

  margin: 0;
}

.title-wrap p {
  margin: 6px 0 0;
  color: #6b7280;
  font-size: 16px;
}

.week-selector {
  display: flex;
  align-items: center;
  gap: 10px;
}

.btn {
  border: 1px solid #d1d5db;
  background: #fff;
  color: #374151;
  height: 34px;
  border-radius: 8px;
  padding: 0 12px;
  cursor: pointer;
}

.btn:hover {
  border-color: #9ca3af;
}

.btn.primary {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}

.week-range {
  font-weight: 600;
  color: #2563eb;
  min-width: 240px;
  text-align: center;
}

.calendar-container {
  overflow-x: auto;
}

.loading-wrap {
  min-height: 280px;
  display: grid;
  place-items: center;
  color: #6b7280;
}

.calendar-table {
  width: 100%;
  border-collapse: collapse;
  min-width: 1000px;
}

.calendar-table th,
.calendar-table td {
  width: 170px;  
  border: 1px solid #dcdfe6;
  padding: 8px;
  text-align: center;
}

.room-header {
  width: 150px;
  background-color: #f5f7fa;
  font-weight: 600;
}

.calendar-table th {
  background-color: #f5f7fa;
  font-weight: 600;
  padding: 12px 8px;
}

.calendar-table th.today {
  background-color: #ecf5ff;
  color: #409eff;
}

.day-header {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.day-name {
  font-size: 14px;
}

.day-date {
  font-size: 12px;
  color: #909399;
}

.room-cell {
  background-color: #fafafa;
  width: 150px;
}

.room-info {
  text-align: left;
}

.room-name {
  font-weight: 600;
  margin-bottom: 4px;
}

.room-detail {
  font-size: 12px;
  color: #909399;
}

.today-cell {
  background-color: #f0f9ff;
}

.day-events {

  min-height: 80px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 4px;
}

.event-item {
  width: 100%;  
  padding: 6px;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
  text-align: left;
  font-size: 12px;
}

.event-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 2px 8px rgba(0, 0, 0, 0.15);
}

.event-approved {
  background-color: #dcfce7;
  border-left: 3px solid #67c23a;
}

.event-pending {
  background-color: #fef0f0;
  border-left: 3px solid #e6a23c;
}

.event-time {
  font-weight: 600;
  color: #303133;
  margin-bottom: 2px;
}

.event-topic {
  color: #606266;
  margin-bottom: 2px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.event-applicant {
  font-size: 11px;
  color: #909399;
}

.empty-cell {
  text-align: center;
  color: #909399;
  padding: 40px;
}

.modal-mask {
  position: fixed;
  inset: 0;
  background: rgba(17, 24, 39, 0.45);
  display: grid;
  place-items: center;
  z-index: 2000;
}

.modal-panel {
  width: 92%;
  max-width: 520px;
  background: #fff;
  border-radius: 12px;
  border: 1px solid #e5e7eb;
  box-shadow: 0 20px 50px rgba(0, 0, 0, 0.15);
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 14px;
  border-bottom: 1px solid #f1f5f9;
}

.modal-header h4 {
  margin: 0;
}

.modal-close {
  border: none;
  background: transparent;
  color: #6b7280;
  font-size: 22px;
  cursor: pointer;
}

.detail-list {
  padding: 10px 14px 14px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.detail-item {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  border: 1px solid #f1f5f9;
  border-radius: 8px;
  background: #fafafa;
  padding: 9px 10px;
}

.detail-item span {
  color: #6b7280;
}

.detail-item strong {
  color: #111827;
  text-align: right;
}

.status-pill {
  display: inline-block;
  border-radius: 999px;
  padding: 2px 10px;
  font-weight: 600;
}

.status-pill.ok {
  color: #166534;
  background: #dcfce7;
}

.status-pill.pending {
  color: #92400e;
  background: #fef3c7;
}

@media (max-width: 900px) {
  .toolbar {
    flex-direction: column;
    align-items: flex-start;
  }

  .week-selector {
    flex-wrap: wrap;
  }

  .week-range {
    min-width: 0;
  }
}
</style>
