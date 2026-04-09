<template>
  <div class="home-page">
    <div class="welcome-banner">
      <div>
        <h2>欢迎回来，{{ userStore.userInfo?.realName || '用户' }}</h2>
        <p>这里是会议室预约系统首页，可快速查看统计概览和最新公告。</p>
      </div>
      <el-button type="primary" @click="$router.push('/reservations/create')">立即预约</el-button>
    </div>

    <el-row :gutter="16" class="stat-row">
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <div class="stat-title">今日预约总数</div>
          <div class="stat-value">{{ summary.todayBookings }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <div class="stat-title">本月预约总数</div>
          <div class="stat-value">{{ summary.monthBookings }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <div class="stat-title">活跃会议室数</div>
          <div class="stat-value">{{ summary.activeRooms }}</div>
        </el-card>
      </el-col>
      <el-col :xs="24" :sm="12" :md="6">
        <el-card class="stat-card">
          <div class="stat-title">未读消息</div>
          <div class="stat-value">{{ summary.unreadNotifications }}</div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="home-main-row">
      <el-col :xs="24" :lg="15">
        <el-card class="carousel-card">
          <template #header>
            <div class="card-header">
              <span>会议室轮播图</span>
              <el-button link type="primary" @click="$router.push('/rooms')">查看会议室</el-button>
            </div>
          </template>
          <el-carousel v-if="carouselRooms.length > 0" :interval="4000" trigger="click" height="340px">
            <el-carousel-item v-for="room in carouselRooms" :key="room.id">
              <div class="carousel-item">
                <el-image
                  :src="room.imageUrl || fallbackRoomImage"
                  fit="cover"
                  class="carousel-image"
                  :preview-src-list="room.imageUrl ? [room.imageUrl] : []"
                  preview-teleported
                />
                <div class="carousel-caption">
                  <div class="room-name">{{ room.roomName }}</div>
                  <div class="room-meta">{{ room.building }}-{{ room.roomNo }} · 容量 {{ room.capacity }} 人</div>
                </div>
              </div>
            </el-carousel-item>
          </el-carousel>
          <el-empty v-else description="暂无可展示会议室图片" />
        </el-card>

        <el-card class="quick-card">
          <template #header>
            <span>快速入口</span>
          </template>
          <div class="quick-actions">
            <el-button @click="$router.push('/rooms')">会议室列表</el-button>
            <el-button @click="$router.push('/calendar')">会议日历</el-button>
            <el-button @click="$router.push('/reservations')">我的预约</el-button>
            <el-button @click="$router.push('/my-room-repairs')">我的报修</el-button>
            <el-button @click="$router.push('/stats')">统计分析</el-button>
          </div>
        </el-card>
      </el-col>
      <el-col :xs="24" :lg="9">
        <div class="right-panels">
          <el-card>
            <template #header>
              <div class="card-header">
                <span>最新公告</span>
                <el-button link type="primary" @click="$router.push('/announcements')">查看全部</el-button>
              </div>
            </template>
            <div v-if="announcements.length > 0" class="notice-list">
              <div v-for="item in announcements" :key="item.id" class="notice-item" @click="$router.push(`/announcements/${item.id}`)">
                <div class="notice-title">{{ item.title }}</div>
                <div class="notice-content">{{ item.summary || item.content || '' }}</div>
              </div>
            </div>
            <el-empty v-else description="暂无公告" />
          </el-card>

          <el-card>
            <template #header>
              <div class="card-header">
                <span>最新消息</span>
                <el-button link type="primary" @click="$router.push('/notifications')">查看全部</el-button>
              </div>
            </template>
            <div v-if="messages.length > 0" class="notice-list">
              <div v-for="item in messages" :key="item.id" class="notice-item" @click="$router.push('/notifications')">
                <div class="notice-title">{{ item.title }}</div>
                <div class="notice-content">{{ item.content }}</div>
              </div>
            </div>
            <el-empty v-else description="暂无消息" />
          </el-card>
        </div>
      </el-col>
    </el-row>

  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { announcementApi, notificationApi, roomApi, statsApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const summary = reactive({
  todayBookings: 0,
  monthBookings: 0,
  activeRooms: 0,
  unreadNotifications: 0
})

const announcements = ref([])
const messages = ref([])
const carouselRooms = ref([])
const fallbackRoomImage = 'https://picsum.photos/1200/500?blur=1'

const loadSummary = async () => {
  try {
    const [daily, monthly, roomUsage, unread] = await Promise.all([
      statsApi.bookingDaily(),
      statsApi.bookingMonthly(),
      statsApi.roomUsage(),
      notificationApi.list({ pageNum: 1, pageSize: 1, isRead: 0, isAnnouncement: false })
    ])
    const today = new Date().toISOString().slice(0, 10)
    const thisMonth = new Date().toISOString().slice(0, 7)

    const dailyHit = (daily || []).find(item => (item.bookingDate || '').startsWith(today))
    const monthlyHit = (monthly || []).find(item => (item.bookingMonth || '').startsWith(thisMonth))

    summary.todayBookings = Number(dailyHit?.bookingCount || 0)
    summary.monthBookings = Number(monthlyHit?.bookingCount || 0)
    summary.activeRooms = (roomUsage || []).length
    summary.unreadNotifications = Number(unread?.total || 0)
  } catch (error) {
    console.error(error)
  }
}

const loadNotifications = async () => {
  try {
    const [announcementRes, messageRes] = await Promise.all([
      announcementApi.list({ pageNum: 1, pageSize: 3 }),
      notificationApi.list({ pageNum: 1, pageSize: 3, isAnnouncement: false })
    ])
    announcements.value = announcementRes.records || []
    messages.value = messageRes.records || []
  } catch (error) {
    console.error(error)
  }
}

const loadCarouselRooms = async () => {
  try {
    const res = await roomApi.list({ pageNum: 1, pageSize: 20, status: 'AVAILABLE' })
    const rooms = res.records || []
    carouselRooms.value = rooms.slice(0, 8)
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadSummary()
  loadNotifications()
  loadCarouselRooms()
})
</script>

<style scoped>
.home-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
}

.welcome-banner {
  background: linear-gradient(135deg, #3b82f6, #2563eb);
  color: white;
  border-radius: 14px;
  padding: 20px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.welcome-banner h2 {
  margin: 0 0 8px;
}

.welcome-banner p {
  margin: 0;
  opacity: 0.92;
}

.stat-row {
  margin: 0;
}

.stat-card {
  border-radius: 12px;
}

.stat-title {
  color: #6b7280;
  font-size: 13px;
}

.stat-value {
  margin-top: 8px;
  font-size: 26px;
  font-weight: 600;
  color: #111827;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.home-main-row {
  margin: 0;
}

.carousel-card :deep(.el-card__body) {
  padding: 0 12px 12px;
}

.carousel-item {
  position: relative;
  width: 100%;
  height: 340px;
}

.carousel-image {
  width: 100%;
  height: 100%;
  border-radius: 8px;
}

.carousel-caption {
  position: absolute;
  left: 0;
  right: 0;
  bottom: 0;
  padding: 12px 14px;
  background: linear-gradient(180deg, rgba(0, 0, 0, 0) 0%, rgba(0, 0, 0, 0.65) 100%);
  color: #fff;
  border-radius: 0 0 8px 8px;
}

.room-name {
  font-size: 16px;
  font-weight: 600;
}

.room-meta {
  margin-top: 4px;
  font-size: 13px;
  opacity: 0.95;
}

.right-panels {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.quick-card {
  margin-top: 16px;
}

.notice-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.notice-item {
  padding: 10px 12px;
  border: 1px solid #eef2f7;
  border-radius: 8px;
  cursor: pointer;
}

.notice-item:hover {
  border-color: #dbeafe;
  background: #f8fbff;
}

.notice-title {
  font-weight: 600;
  color: #111827;
}

.notice-content {
  margin-top: 4px;
  color: #4b5563;
  font-size: 13px;
  overflow: hidden;
  text-overflow: ellipsis;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.notify-title {
  font-weight: 600;
  margin-bottom: 6px;
}

.notify-content {
  color: #4b5563;
}

.quick-actions {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 10px;
}
</style>
