<template>
  <div class="stats-dashboard" v-loading="loading">
    <div class="dashboard-hero">
      <h2>统计与分析</h2>
      <p>多维度查看会议室使用与预约趋势</p>
    </div>

    <div class="kpi-grid">
      <div class="kpi-card">
        <span class="label">总预约量</span>
        <strong>{{ totalBookings }}</strong>
      </div>
      <div class="kpi-card">
        <span class="label">近7天预约</span>
        <strong>{{ last7DaysBookings }}</strong>
      </div>
      <div class="kpi-card">
        <span class="label">累计使用时长</span>
        <strong>{{ totalUsageHours }}h</strong>
      </div>
      <div class="kpi-card">
        <span class="label">审批通过率</span>
        <strong>{{ latestApprovalRate }}%</strong>
      </div>
    </div>

    <div class="panel-grid two-col">
      <section class="panel">
        <div class="panel-title">每日预约趋势</div>
        <svg class="line-chart" viewBox="0 0 700 260" preserveAspectRatio="none">
          <polyline class="line-bg" :points="lineChartPoints" />
          <polyline class="line-main" :points="lineChartPoints" />
          <circle
            v-for="(point, index) in lineChartDots"
            :key="`dot-${index}`"
            :cx="point.x"
            :cy="point.y"
            r="4"
            class="line-dot"
          />
        </svg>
        <div class="axis-labels">
          <span v-for="item in dailyData" :key="`daily-${item.booking_date || item.bookingDate}`">
            {{ shortDate(item.booking_date || item.bookingDate) }}
          </span>
        </div>
      </section>

      <section class="panel">
        <div class="panel-title">月度预约柱状图</div>
        <div class="bar-chart">
          <div v-for="item in monthlyData" :key="`month-${item.booking_month || item.bookingMonth}`" class="bar-col">
            <div class="bar-wrap">
              <div class="bar-fill" :style="{ height: monthlyBarHeight(item) }"></div>
            </div>
            <span class="bar-value">{{ item.booking_count || item.bookingCount || 0 }}</span>
            <span class="bar-label">{{ monthLabel(item.booking_month || item.bookingMonth) }}</span>
          </div>
        </div>
      </section>
    </div>

    <div class="panel-grid two-col">
      <section class="panel">
        <div class="panel-title">会议室热度排行（Top 8）</div>
        <div class="rank-list" v-if="rankRooms.length">
          <div class="rank-item" v-for="(item, index) in rankRooms" :key="`rank-${index}`">
            <span class="rank-index">{{ index + 1 }}</span>
            <span class="rank-name">{{ item.roomName }}</span>
            <div class="rank-bar"><i :style="{ width: rankWidth(item.frequency) }"></i></div>
            <span class="rank-num">{{ item.frequency }}</span>
          </div>
        </div>
        <div class="empty-tip" v-else>暂无数据</div>
      </section>

      <section class="panel approval-panel">
        <div class="panel-title">审批效率</div>
        <div class="ring-wrap">
          <div class="ring" :style="ringStyle">
            <div class="ring-inner">
              <strong>{{ latestApprovalRate }}%</strong>
              <span>通过率</span>
            </div>
          </div>
          <div class="approval-list" v-if="approvalRateData.length">
            <div class="approval-row" v-for="item in approvalRateData" :key="`approval-${item.stat_month || item.statMonth}`">
              <span>{{ monthLabel(item.stat_month || item.statMonth) }}</span>
              <span>{{ item.approved_count || item.approvedCount || 0 }}/{{ item.reviewed_count || item.reviewedCount || 0 }}</span>
            </div>
          </div>
        </div>
      </section>
    </div>

    <section class="panel usage-panel">
      <div class="panel-title">会议室使用时长与次数</div>
      <div class="simple-table" v-if="roomUsageData.length">
        <div class="thead">
          <span>会议室</span>
          <span>使用次数</span>
          <span>使用时长(小时)</span>
        </div>
        <div class="trow" v-for="(row, idx) in roomUsageData" :key="`usage-${idx}`">
          <span>{{ row.room_name || row.roomName || '-' }}</span>
          <span>{{ row.usage_count || row.usageCount || 0 }}</span>
          <span>{{ Number(row.usage_hours || row.usageHours || 0).toFixed(1) }}</span>
        </div>
      </div>
      <div class="empty-tip" v-else>暂无数据</div>
    </section>
  </div>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { statsApi } from '@/api'

const loading = ref(false)
const roomUsageData = ref([])
const roomFrequencyData = ref([])
const dailyData = ref([])
const monthlyData = ref([])
const approvalRateData = ref([])

const totalBookings = computed(() => {
  return dailyData.value.reduce((sum, item) => sum + Number(item.booking_count || item.bookingCount || 0), 0)
})

const last7DaysBookings = computed(() => {
  const last7 = dailyData.value.slice(-7)
  return last7.reduce((sum, item) => sum + Number(item.booking_count || item.bookingCount || 0), 0)
})

const totalUsageHours = computed(() => {
  return roomUsageData.value
    .reduce((sum, item) => sum + Number(item.usage_hours || item.usageHours || 0), 0)
    .toFixed(1)
})

const latestApprovalRate = computed(() => {
  if (!approvalRateData.value.length) return 0
  const last = approvalRateData.value[approvalRateData.value.length - 1]
  return Number(last.approval_rate_percent || last.approvalRatePercent || 0)
})

const monthlyMax = computed(() => {
  const values = monthlyData.value.map(item => Number(item.booking_count || item.bookingCount || 0))
  return Math.max(...values, 1)
})

const rankRooms = computed(() => {
  return (roomFrequencyData.value || [])
    .map(item => ({
      roomName: item.room_name || item.roomName || `会议室${item.room_id || item.roomId || '-'}`,
      frequency: Number(item.booking_frequency || item.bookingFrequency || 0)
    }))
    .sort((a, b) => b.frequency - a.frequency)
    .slice(0, 8)
})

const rankMax = computed(() => Math.max(...rankRooms.value.map(item => item.frequency), 1))

const lineChartDots = computed(() => {
  const points = dailyData.value.map(item => Number(item.booking_count || item.bookingCount || 0))
  if (!points.length) return []
  const max = Math.max(...points, 1)
  const min = Math.min(...points, 0)
  const width = 700
  const height = 260
  const left = 24
  const right = 24
  const top = 20
  const bottom = 24
  const usableW = width - left - right
  const usableH = height - top - bottom
  return points.map((value, index) => {
    const x = points.length === 1 ? left + usableW / 2 : left + (usableW * index) / (points.length - 1)
    const ratio = max === min ? 0.5 : (value - min) / (max - min)
    const y = top + usableH * (1 - ratio)
    return { x, y }
  })
})

const lineChartPoints = computed(() => {
  return lineChartDots.value.map(item => `${item.x},${item.y}`).join(' ')
})

const ringStyle = computed(() => {
  const rate = Math.max(0, Math.min(100, Number(latestApprovalRate.value || 0)))
  return {
    background: `conic-gradient(#0ea5e9 0 ${rate}%, #dbeafe ${rate}% 100%)`
  }
})

const monthlyBarHeight = (item) => {
  const value = Number(item.booking_count || item.bookingCount || 0)
  return `${Math.max(12, Math.round((value / monthlyMax.value) * 140))}px`
}

const rankWidth = (frequency) => {
  return `${Math.max(6, Math.round((Number(frequency || 0) / rankMax.value) * 100))}%`
}

const shortDate = (value) => {
  if (!value) return '-'
  const text = String(value)
  return text.length >= 10 ? text.slice(5, 10) : text
}

const monthLabel = (value) => {
  if (!value) return '-'
  const text = String(value)
  if (text.length >= 7) return text.slice(5, 7) + '月'
  return text
}

const loadStats = async () => {
  loading.value = true
  try {
    const [roomUsage, roomFrequency, daily, monthly, approval] = await Promise.all([
      statsApi.roomUsage(),
      statsApi.roomFrequency(),
      statsApi.bookingDaily(),
      statsApi.bookingMonthly(),
      statsApi.approvalRate()
    ])
    roomUsageData.value = roomUsage || []
    roomFrequencyData.value = roomFrequency || []
    dailyData.value = daily || []
    monthlyData.value = monthly || []
    approvalRateData.value = approval || []
  } catch (error) {
    console.error(error)
    roomUsageData.value = []
    roomFrequencyData.value = []
    dailyData.value = []
    monthlyData.value = []
    approvalRateData.value = []
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadStats()
})
</script>

<style scoped>
.stats-dashboard {
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.dashboard-hero {
  background: linear-gradient(120deg, #dbeafe, #eff6ff);
  border: 1px solid #bfdbfe;
  border-radius: 14px;
  padding: 16px 18px;
}

.dashboard-hero h2 {
  margin: 0;
  color: #1e3a8a;
}

.dashboard-hero p {
  margin: 8px 0 0;
  color: #475569;
}

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
}

.kpi-card {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 12px 14px;
}

.kpi-card .label {
  color: #64748b;
  font-size: 13px;
}

.kpi-card strong {
  display: block;
  margin-top: 6px;
  color: #0f172a;
  font-size: 30px;
  line-height: 1;
}

.panel-grid {
  display: grid;
  gap: 12px;
}

.panel-grid.two-col {
  grid-template-columns: 1.25fr 1fr;
}

.panel {
  background: #fff;
  border: 1px solid #e2e8f0;
  border-radius: 12px;
  padding: 12px;
}

.panel-title {
  color: #0f172a;
  font-weight: 600;
  margin-bottom: 10px;
}

.line-chart {
  width: 100%;
  height: 220px;
  background: linear-gradient(180deg, #f8fbff, #fff);
  border-radius: 10px;
  border: 1px solid #e5edf8;
}

.line-bg {
  fill: none;
  stroke: #bfdbfe;
  stroke-width: 8;
  stroke-linecap: round;
  stroke-linejoin: round;
  opacity: 0.5;
}

.line-main {
  fill: none;
  stroke: #0ea5e9;
  stroke-width: 3;
  stroke-linecap: round;
  stroke-linejoin: round;
}

.line-dot {
  fill: #0369a1;
  stroke: #fff;
  stroke-width: 2;
}

.axis-labels {
  margin-top: 8px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(42px, 1fr));
  gap: 4px;
  color: #64748b;
  font-size: 12px;
  text-align: center;
}

.bar-chart {
  height: 220px;
  border: 1px solid #e5edf8;
  border-radius: 10px;
  padding: 10px;
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(56px, 1fr));
  align-items: end;
  gap: 8px;
  background: linear-gradient(180deg, #f8fbff, #fff);
}

.bar-col {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.bar-wrap {
  height: 150px;
  width: 28px;
  border-radius: 8px;
  background: #e2e8f0;
  display: flex;
  align-items: flex-end;
  overflow: hidden;
}

.bar-fill {
  width: 100%;
  background: linear-gradient(180deg, #38bdf8, #0ea5e9);
}

.bar-value {
  font-size: 12px;
  color: #0f172a;
  font-weight: 600;
}

.bar-label {
  font-size: 12px;
  color: #64748b;
}

.rank-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rank-item {
  display: grid;
  grid-template-columns: 24px 1fr 2fr 42px;
  gap: 8px;
  align-items: center;
}

.rank-index {
  width: 24px;
  height: 24px;
  border-radius: 999px;
  background: #dbeafe;
  color: #1d4ed8;
  display: grid;
  place-items: center;
  font-weight: 600;
  font-size: 12px;
}

.rank-name {
  color: #334155;
  font-size: 13px;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.rank-bar {
  height: 8px;
  background: #e2e8f0;
  border-radius: 999px;
  overflow: hidden;
}

.rank-bar i {
  display: block;
  height: 100%;
  background: linear-gradient(90deg, #60a5fa, #0284c7);
}

.rank-num {
  text-align: right;
  color: #0f172a;
  font-size: 13px;
  font-weight: 600;
}

.approval-panel .ring-wrap {
  display: flex;
  align-items: center;
  gap: 14px;
}

.ring {
  width: 150px;
  height: 150px;
  border-radius: 50%;
  display: grid;
  place-items: center;
}

.ring-inner {
  width: 112px;
  height: 112px;
  border-radius: 50%;
  background: #fff;
  border: 1px solid #e2e8f0;
  display: grid;
  place-items: center;
}

.ring-inner strong {
  color: #0f172a;
  font-size: 26px;
  line-height: 1;
}

.ring-inner span {
  color: #64748b;
  font-size: 12px;
}

.approval-list {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.approval-row {
  display: flex;
  justify-content: space-between;
  border: 1px solid #e2e8f0;
  border-radius: 8px;
  background: #f8fafc;
  padding: 7px 9px;
  font-size: 13px;
  color: #334155;
}

.usage-panel .simple-table {
  border: 1px solid #e2e8f0;
  border-radius: 10px;
  overflow: hidden;
}

.simple-table .thead,
.simple-table .trow {
  display: grid;
  grid-template-columns: 1.6fr 1fr 1fr;
  gap: 8px;
  padding: 10px 12px;
  align-items: center;
}

.simple-table .thead {
  background: #f1f5f9;
  color: #334155;
  font-weight: 600;
}

.simple-table .trow {
  border-top: 1px solid #f1f5f9;
  color: #475569;
}

.empty-tip {
  min-height: 110px;
  display: grid;
  place-items: center;
  color: #94a3b8;
}

@media (max-width: 980px) {
  .kpi-grid,
  .panel-grid.two-col {
    grid-template-columns: 1fr;
  }

  .approval-panel .ring-wrap {
    flex-direction: column;
  }
}
</style>
