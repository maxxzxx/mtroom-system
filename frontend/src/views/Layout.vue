<template>
  <el-container class="layout-container">
    <el-header class="top-header">
      <div class="header-content">
        <div class="brand" @click="$router.push('/home')">
          <el-icon><OfficeBuilding /></el-icon>
          <span>校园会议室预约系统</span>
        </div>

        <el-menu
          :default-active="$route.path"
          mode="horizontal"
          router
          class="top-nav"
          background-color="transparent"
          text-color="#1f2937"
          active-text-color="#2563eb"
        >
          <el-menu-item index="/home"><el-icon><House /></el-icon><span>首页</span></el-menu-item>
          <el-menu-item index="/rooms" v-if="userStore.hasPermission('room.view')"><el-icon><OfficeBuilding /></el-icon><span>会议室</span></el-menu-item>
          <el-menu-item index="/calendar" v-if="userStore.hasPermission('calendar.view')"><el-icon><Calendar /></el-icon><span>日历</span></el-menu-item>
          <el-menu-item index="/reservations/create" v-if="userStore.hasPermission('reservation.create')"><el-icon><Plus /></el-icon><span>预约</span></el-menu-item>
          <el-menu-item index="/forum" v-if="userStore.hasPermission('forum.use')"><el-icon><ChatDotRound /></el-icon><span>在线交流</span></el-menu-item>
          <el-menu-item index="/announcements" v-if="userStore.hasPermission('announcement.view')"><el-icon><Notification /></el-icon><span>公告通知</span></el-menu-item>
          <el-sub-menu index="/personal-manage">
            <template #title><el-icon><User /></el-icon><span>个人管理</span></template>
            <el-menu-item index="/reservations" v-if="userStore.hasPermission('reservation.mine')"><el-icon><Document /></el-icon><span>我的预约</span></el-menu-item>
            <el-menu-item index="/my-room-repairs" v-if="userStore.hasPermission('repair.mine')"><el-icon><Tools /></el-icon><span>我的报修</span></el-menu-item>
            <el-menu-item index="/profile" v-if="userStore.hasPermission('profile.manage')"><el-icon><Avatar /></el-icon><span>个人档案</span></el-menu-item>
          </el-sub-menu>
          <el-sub-menu index="/approval-manage" v-if="userStore.hasAnyPermission(['approval.manage', 'repair.approve'])">
            <template #title><el-icon><Check /></el-icon><span>审批管理</span></template>
            <el-menu-item index="/approvals" v-if="userStore.hasPermission('approval.manage')"><el-icon><Select /></el-icon><span>会议审批</span></el-menu-item>
            <el-menu-item index="/room-repairs" v-if="userStore.hasPermission('repair.approve')"><el-icon><Tools /></el-icon><span>报修审批</span></el-menu-item>
          </el-sub-menu>
          <el-sub-menu index="/account-content-manage" v-if="userStore.hasAnyPermission(['user.manage', 'announcement.manage', 'forum.manage', 'role.manage', 'room.manage', 'checkin.board.view'])">
            <template #title><el-icon><Management /></el-icon><span>运营管理</span></template>
            <el-menu-item index="/users" v-if="userStore.hasPermission('user.manage')"><el-icon><User /></el-icon><span>用户管理</span></el-menu-item>
            <el-menu-item index="/room-manage" v-if="userStore.hasPermission('room.manage')"><el-icon><OfficeBuilding /></el-icon><span>会议室管理</span></el-menu-item>
            <el-menu-item index="/announcement-manage" v-if="userStore.hasPermission('announcement.manage')"><el-icon><Notification /></el-icon><span>公告管理</span></el-menu-item>
            <el-menu-item index="/forum-manage" v-if="userStore.hasPermission('forum.manage')"><el-icon><Tickets /></el-icon><span>帖子管理</span></el-menu-item>
            <el-menu-item index="/checkin-board" v-if="userStore.hasPermission('checkin.board.view')"><el-icon><Tickets /></el-icon><span>签到看板</span></el-menu-item>

            <el-menu-item index="/role-permissions" v-if="userStore.hasPermission('role.manage')"><el-icon><Setting /></el-icon><span>角色权限</span></el-menu-item>
          </el-sub-menu>
          <el-menu-item index="/stats" v-if="userStore.hasPermission('stats.view')"><el-icon><DataAnalysis /></el-icon><span>统计分析</span></el-menu-item>
          <!-- <el-menu-item index="/notifications"><el-icon><Bell /></el-icon><span>消息通知</span></el-menu-item> -->
        </el-menu>

        <div class="header-right">
          <el-badge :value="unreadCount" :hidden="unreadCount === 0" class="notification-badge">
            <el-button circle @click="$router.push('/notifications')">
              <el-icon><Bell /></el-icon>
            </el-button>
          </el-badge>
          <el-dropdown @command="handleCommand">
            <span class="user-name">
              <el-avatar :size="30">{{ (userStore.userInfo?.realName || 'U').slice(0, 1) }}</el-avatar>
              {{ userStore.userInfo?.realName }}
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人档案</el-dropdown-item>
                <el-dropdown-item command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </div>
    </el-header>

    <el-main class="page-main">
      <router-view />
    </el-main>

    <!-- AI 助手 -->
    <AiAssistant />
  </el-container>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { notificationApi } from '@/api'
import AiAssistant from '@/components/AiAssistant.vue'

const router = useRouter()
const userStore = useUserStore()
const unreadCount = ref(0)

const loadUnreadCount = async () => {
  try {
    const res = await notificationApi.list({ pageNum: 1, pageSize: 1, isRead: 0 })
    unreadCount.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const handleCommand = (command) => {
  if (command === 'profile') {
    router.push('/profile')
    return
  }
  if (command === 'logout') {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  }
}

onMounted(() => {
  loadUnreadCount()
})
</script>

<style scoped>
.layout-container {
  height: 100vh;
  background: #f3f6fb;
}

.top-header {
  background: #fff;
  color: #111827;
  border-bottom: 1px solid #e5e7eb;
  box-shadow: 0 4px 18px rgba(31, 41, 55, 0.06);
  height: 66px;
  padding: 0 16px;
}

.header-content {
  display: flex;
  align-items: center;
  height: 100%;
  gap: 14px;
}

.brand {
  min-width: 220px;
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 700;
  color: #1d4ed8;
  cursor: pointer;
}

.top-nav {
  flex: 1;
  border-bottom: none;
}

.header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.notification-badge {
  cursor: pointer;
}

.user-name {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
}

.page-main {
  padding: 18px;
}
</style>
