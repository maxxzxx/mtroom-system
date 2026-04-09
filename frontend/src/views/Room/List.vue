<template>
  <div class="room-list-page" v-loading="loading">
    <div class="hero-wrap">
      <div class="hero-main">
        <h2>会议室空间中心</h2>
        <p>快速筛选并查看适合的会议室，沉浸式浏览空间信息</p>
      </div>
      <div class="hero-metrics">
        <div class="metric-card">
          <span class="metric-label">会议室总数</span>
          <span class="metric-value">{{ roomData.length }}</span>
        </div>
        <div class="metric-card">
          <span class="metric-label">当前可用</span>
          <span class="metric-value">{{ availableCount }}</span>
        </div>
        <div class="metric-card">
          <span class="metric-label">维护中</span>
          <span class="metric-value">{{ maintenanceCount }}</span>
        </div>
      </div>
    </div>

    <el-card class="filter-card" shadow="never">
      <div class="filter-header">
        <span>智能筛选</span>
        <el-button text type="primary" @click="resetFilters">重置条件</el-button>
      </div>
      <el-form :inline="true" class="filter-form">
        <el-form-item>
          <el-select v-model="queryForm.building" placeholder="全部区域" clearable style="width: 180px;">
            <el-option v-for="item in buildingOptions" :key="item" :label="formatBuilding(item)" :value="item" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="queryForm.sizeLevel" placeholder="全部规模" clearable style="width: 180px;">
            <el-option label="小型" value="SMALL" />
            <el-option label="中型" value="MEDIUM" />
            <el-option label="大型" value="LARGE" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-select v-model="queryForm.status" placeholder="全部状态" clearable style="width: 180px;">
            <el-option label="空置" value="AVAILABLE" />
            <el-option label="维护中" value="MAINTENANCE" />
            <el-option label="停用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-input v-model="queryForm.keyword" placeholder="会议室编号 / 名称" clearable style="width: 240px;" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleSearch">查询</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <div v-if="pagedRooms.length" class="room-grid">
      <el-card v-for="room in pagedRooms" :key="room.id" class="room-card" shadow="hover" @click="handleDetail(room)">
        <div class="room-image-wrap">
          <el-image
            :src="room.imageUrl || defaultImage"
            fit="cover"
            class="room-image"
            :preview-src-list="room.imageUrl ? [room.imageUrl] : []"
            preview-teleported
          />
          <div class="room-overlay"></div>
          <div class="room-topbar">
            <el-tag size="small" effect="dark" class="building-tag">{{ formatBuilding(room.building) }}</el-tag>
            <el-tag size="small" :type="statusTagType(room.status)">{{ statusMap[room.status] || '未知' }}</el-tag>
          </div>
          <div class="room-titlebar">
            <h4>{{ room.roomName || '未命名会议室' }}</h4>
            <span>{{ room.roomCode || '-' }}</span>
          </div>
        </div>

        <div class="room-info">
          <div class="info-chip"><el-icon><Location /></el-icon><span>位置 {{ formatBuilding(room.building) }} {{ room.roomNo || '' }}</span></div>
          <div class="info-chip"><el-icon><User /></el-icon><span>规模 {{ sizeText(room.capacity) }}</span></div>
          <div class="info-chip"><el-icon><Avatar /></el-icon><span>容纳 {{ room.capacity || 0 }} 人</span></div>
        </div>
      </el-card>
    </div>
    <el-empty v-else description="暂无符合条件的会议室" />

    <el-pagination
      v-model:current-page="queryForm.pageNum"
      v-model:page-size="queryForm.pageSize"
      :total="filteredRooms.length"
      :page-sizes="[6, 12, 18]"
      layout="total, sizes, prev, pager, next"
      class="pagination"
    />

    <el-dialog v-model="detailVisible" title="会议室详情" width="640px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="会议室编号">{{ detailRoom?.roomCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="会议室名称">{{ detailRoom?.roomName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="楼栋">{{ formatBuilding(detailRoom?.building) }}</el-descriptions-item>
        <el-descriptions-item label="房间号">{{ detailRoom?.roomNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="容纳人数">{{ detailRoom?.capacity || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusMap[detailRoom?.status] || '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detailRoom?.remark || '-' }}</el-descriptions-item>
        <el-descriptions-item label="会议室图片" :span="2">
          <el-image
            v-if="detailRoom?.imageUrl"
            :src="detailRoom.imageUrl"
            style="width: 320px; height: 200px; border-radius: 6px;"
            fit="cover"
            :preview-src-list="[detailRoom.imageUrl]"
            preview-teleported
          />
          <span v-else style="color: #909399;">暂无图片</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, ref, reactive, onMounted } from 'vue'
import { roomApi } from '@/api'

const queryForm = reactive({
  pageNum: 1,
  pageSize: 6,
  keyword: '',
  status: '',
  building: '',
  sizeLevel: ''
})

const roomData = ref([])
const detailVisible = ref(false)
const detailRoom = ref(null)
const loading = ref(false)

const defaultImage = 'https://picsum.photos/900/520?blur=1'

const statusMap = {
  AVAILABLE: '空置',
  MAINTENANCE: '维护中',
  DISABLED: '停用'
}

const loadData = async () => {
  loading.value = true
  try {
    const res = await roomApi.list({
      pageNum: 1,
      pageSize: 500,
      keyword: queryForm.keyword,
      status: queryForm.status
    })
    roomData.value = res.records || []
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleDetail = (row) => {
  detailRoom.value = { ...row }
  detailVisible.value = true
}

const sizeText = (capacity) => {
  const cap = Number(capacity || 0)
  if (cap >= 20) return '大型'
  if (cap >= 10) return '中型'
  if (cap > 0) return '小型'
  return '-'
}

const sizeLevel = (capacity) => {
  const cap = Number(capacity || 0)
  if (cap >= 20) return 'LARGE'
  if (cap >= 10) return 'MEDIUM'
  if (cap > 0) return 'SMALL'
  return ''
}

const statusTagType = (status) => {
  if (status === 'AVAILABLE') return 'success'
  if (status === 'MAINTENANCE') return 'warning'
  if (status === 'DISABLED') return 'danger'
  return 'info'
}

const formatBuilding = (building) => {
  if (!building) return '未分区'
  const text = String(building).trim()
  if (!text) return '未分区'
  return text.endsWith('栋') ? text : `${text}栋`
}

const buildingOptions = computed(() => {
  return [...new Set(roomData.value.map(item => item.building).filter(Boolean))]
})

const availableCount = computed(() => roomData.value.filter(item => item.status === 'AVAILABLE').length)
const maintenanceCount = computed(() => roomData.value.filter(item => item.status === 'MAINTENANCE').length)

const filteredRooms = computed(() => {
  return roomData.value.filter((item) => {
    if (queryForm.building && item.building !== queryForm.building) return false
    if (queryForm.sizeLevel && sizeLevel(item.capacity) !== queryForm.sizeLevel) return false
    return true
  })
})

const pagedRooms = computed(() => {
  const start = (queryForm.pageNum - 1) * queryForm.pageSize
  return filteredRooms.value.slice(start, start + queryForm.pageSize)
})

const handleSearch = async () => {
  queryForm.pageNum = 1
  await loadData()
}

const resetFilters = async () => {
  queryForm.keyword = ''
  queryForm.status = ''
  queryForm.building = ''
  queryForm.sizeLevel = ''
  queryForm.pageNum = 1
  await loadData()
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.room-list-page {
  width: 100%;
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
}

.hero-wrap {
  border-radius: 16px;
  margin-bottom: 16px;
  padding: 16px 18px;
  background: linear-gradient(120deg, var(--el-color-primary-light-9), var(--el-fill-color-light));
  border: 1px solid var(--el-border-color-lighter);
  display: flex;
  gap: 16px;
  justify-content: space-between;
  align-items: stretch;
}

.hero-main h2 {
  margin: 0;
  font-size: 26px;
  color: var(--el-text-color-primary);
}

.hero-main p {
  margin: 8px 0 0;
  color: var(--el-text-color-secondary);
}

.hero-metrics {
  display: grid;
  grid-template-columns: repeat(3, minmax(120px, 1fr));
  gap: 10px;
  min-width: 430px;
}

.metric-card {
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 12px;
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.metric-label {
  color: var(--el-text-color-secondary);
  font-size: 12px;
}

.metric-value {
  margin-top: 6px;
  color: var(--el-text-color-primary);
  font-size: 26px;
  font-weight: 700;
}

.filter-card {
  margin-bottom: 18px;
  border-radius: 12px;
  border: 1px solid var(--el-border-color-lighter);
}

.filter-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  color: var(--el-text-color-primary);
  font-weight: 600;
}

.filter-form {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.room-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(360px, 1fr));
  gap: 18px;
}

.room-card {
  border-radius: 14px;
  overflow: hidden;
  cursor: pointer;
  border: 1px solid var(--el-border-color-lighter);
  transition: transform .2s ease, box-shadow .2s ease;
}

.room-card:hover {
  transform: translateY(-4px);
}

.room-image-wrap {
  position: relative;
}

.room-image {
  width: 100%;
  height: 220px;
  display: block;
}

.room-overlay {
  position: absolute;
  inset: 0;
  background: linear-gradient(180deg, transparent 45%, rgba(0, 0, 0, 0.55));
}

.room-topbar {
  position: absolute;
  left: 10px;
  right: 10px;
  top: 10px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.building-tag {
  border: none;
}

.room-titlebar {
  position: absolute;
  left: 12px;
  right: 12px;
  bottom: 12px;
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  gap: 10px;
}

.room-titlebar h4 {
  margin: 0;
  color: #fff;
  font-size: 18px;
  max-width: 65%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.room-titlebar span {
  color: rgba(255, 255, 255, 0.92);
  font-weight: 600;
}

.room-info {
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.info-chip {
  display: flex;
  align-items: center;
  gap: 7px;
  color: var(--el-text-color-secondary);
  background: var(--el-fill-color-extra-light);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 10px;
  min-height: 38px;
  padding: 0 10px;
}

.pagination {
  margin-top: 18px;
  justify-content: center;
}

@media (max-width: 900px) {
  .hero-wrap {
    flex-direction: column;
  }

  .hero-metrics {
    min-width: 0;
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }

  .room-grid {
    grid-template-columns: 1fr;
  }

  .room-image {
    height: 200px;
  }

}
</style>
