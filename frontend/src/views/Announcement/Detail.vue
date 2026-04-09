<template>
  <div class="announcement-detail-page">
    <el-button plain class="back-btn" @click="goBack">
      <el-icon><ArrowLeft /></el-icon>
      返回列表
    </el-button>

    <el-card class="detail-card" shadow="never">
      <h1 class="title">{{ detail.title || '-' }}</h1>
      <div class="meta">
        <span>发布者：{{ detail.publisherName || '管理员' }}</span>
        <span>发布时间：{{ detail.createdAt || '-' }}</span>
      </div>
      <div class="divider" />
      <div class="summary" v-if="detail.summary">{{ detail.summary }}</div>
      <div class="content">{{ detail.content || '-' }}</div>
    </el-card>

    <div class="nav-row">
      <el-card class="nav-card" shadow="never" @click="openPrev">
        <div class="nav-label">上一篇</div>
        <div class="nav-title">{{ prevArticle ? prevArticle.title : '已经是第一篇了' }}</div>
      </el-card>
      <el-card class="nav-card" shadow="never" @click="openNext">
        <div class="nav-label right">下一篇</div>
        <div class="nav-title right">{{ nextArticle ? nextArticle.title : '已经是最后一篇了' }}</div>
      </el-card>
    </div>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { ArrowLeft } from '@element-plus/icons-vue'
import { announcementApi } from '@/api'

const route = useRoute()
const router = useRouter()

const detail = ref({})
const prevArticle = ref(null)
const nextArticle = ref(null)

const loadDetail = async () => {
  const id = Number(route.params.id)
  if (!id) return
  try {
    detail.value = await announcementApi.detail(id)

    const listRes = await announcementApi.list({ pageNum: 1, pageSize: 200 })
    const list = listRes.records || []
    const index = list.findIndex(item => item.id === id)
    prevArticle.value = index > 0 ? list[index - 1] : null
    nextArticle.value = index >= 0 && index < list.length - 1 ? list[index + 1] : null
  } catch (error) {
    console.error(error)
  }
}

const goBack = () => {
  router.push('/announcements')
}

const openPrev = () => {
  if (!prevArticle.value) {
    ElMessage.info('已经是第一篇了')
    return
  }
  router.push(`/announcements/${prevArticle.value.id}`)
  loadDetail()
}

const openNext = () => {
  if (!nextArticle.value) {
    ElMessage.info('已经是最后一篇了')
    return
  }
  router.push(`/announcements/${nextArticle.value.id}`)
  loadDetail()
}

onMounted(() => {
  loadDetail()
})
</script>

<style scoped>
.announcement-detail-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  width: 100%;
  max-width: 1020px;
  margin: 0 auto;
}

.back-btn {
  width: 110px;
}

.detail-card {
  border-radius: 10px;
}

.title {
  text-align: center;
  font-size: 40px;
  color: #334155;
  margin: 4px 0 16px;
}

.meta {
  display: flex;
  justify-content: center;
  gap: 24px;
  color: #94a3b8;
  font-size: 14px;
}

.divider {
  margin: 14px 0 18px;
  border-top: 2px solid #60a5fa;
}

.summary {
  color: #475569;
  font-size: 16px;
  margin-bottom: 12px;
  line-height: 1.8;
}

.content {
  min-height: 220px;
  line-height: 2;
  color: #334155;
  white-space: pre-wrap;
}

.nav-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14px;
}

.nav-card {
  cursor: pointer;
  border-radius: 10px;
}

.nav-label {
  color: #94a3b8;
  margin-bottom: 6px;
}

.nav-title {
  color: #334155;
  font-size: 24px;
}

.right {
  text-align: right;
}

@media (max-width: 900px) {
  .title {
    font-size: 28px;
  }

  .nav-row {
    grid-template-columns: 1fr;
  }
}
</style>
