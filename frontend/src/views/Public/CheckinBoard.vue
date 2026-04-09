<template>
  <div class="checkin-board-page">
    <el-card>
      <template #header>
        <div class="header-row">
          <h3>会议室签到码</h3>
          <div class="header-actions">
            <span class="tip">每分钟自动刷新，剩余 {{ remainSeconds }} 秒</span>
            <el-button size="small" @click="loadCodes">手动刷新</el-button>
            <el-button size="small" type="primary" @click="$router.push('/login')">返回登录</el-button>
          </div>
        </div>
      </template>

      <!-- 大醒目的签到码显示区域 -->
      <div class="code-container">
        <div class="code-label">当前签到码</div>
        <div class="code-display">{{ checkinCode }}</div>
        <div class="code-expire">有效期至 {{ expireAt }}</div>
      </div>

      <el-divider />

      <div class="rooms-title">可用会议室列表</div>
      <el-table :data="tableData" stripe>
        <el-table-column prop="roomCode" label="会议室编号" width="140" />
        <el-table-column label="会议室" min-width="220">
          <template #default="{ row }">
            {{ row.roomName }}（{{ row.building }}-{{ row.roomNo }}）
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { roomApi } from '@/api'

const checkinCode = ref('')
const expireAt = ref('')
const tableData = ref([])
const remainSeconds = ref(60)
let ticker = null

const loadCodes = async () => {
  try {
    const data = await roomApi.checkinCodes()
    checkinCode.value = data.checkinCode || ''
    expireAt.value = data.expireAt || ''
    tableData.value = data.rooms || []
    remainSeconds.value = 60
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadCodes()
  ticker = setInterval(() => {
    remainSeconds.value -= 1
    if (remainSeconds.value <= 0) {
      loadCodes()
    }
  }, 1000)
})

onBeforeUnmount(() => {
  if (ticker) {
    clearInterval(ticker)
    ticker = null
  }
})
</script>

<style scoped>
.checkin-board-page {
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
}

.header-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 12px;
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.tip {
  color: #64748b;
  font-size: 13px;
}

/* 签到码显示区域的醒目样式 */
.code-container {
  text-align: center;
  padding: 40px 20px;
  background: linear-gradient(135deg, #1d4ed8 0%, #0284c7 52%, #0ea5e9 100%);
  border-radius: 12px;
  border: 1px solid #bfdbfe;
  color: white;
  margin-bottom: 20px;
  box-shadow: 0 14px 30px rgba(2, 132, 199, 0.22);
}

.code-label {
  font-size: 16px;
  margin-bottom: 12px;
  opacity: 0.92;
}

.code-display {
  font-size: 72px;
  font-weight: bold;
  letter-spacing: 8px;
  font-family: 'Courier New', monospace;
  margin: 20px 0;
  text-shadow: 0 4px 14px rgba(3, 37, 65, 0.35);
}

.code-expire {
  font-size: 14px;
  margin-top: 12px;
  opacity: 0.9;
}

.rooms-title {
  font-size: 15px;
  color: #0f172a;
  margin-bottom: 12px;
  font-weight: 600;
}
</style>
