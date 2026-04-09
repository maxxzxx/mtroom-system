<template>
  <div class="announcement-page">
    <div class="hero-wrap">
      <div class="hero-main">
        <h2>公告通知</h2>
        <p>及时查看系统公告与运营通知，掌握会议室相关信息更新</p>
      </div>
    </div>

    <el-card class="top-card" shadow="never">
      <div class="search-wrap">
        <el-input
          v-model="keyword"
          placeholder="搜索公告标题"
          clearable
          class="search-input"
          @keyup.enter="doSearch"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <el-button type="primary" round @click="doSearch">搜索</el-button>
        <el-button v-if="userStore.hasRole('ADMIN')" type="success" round @click="publishVisible = true">发布</el-button>
      </div>
    </el-card>

    <div class="content-grid">
      <el-card class="category-card" shadow="never">
        <template #header>
          <div class="block-title">公告分类</div>
        </template>
        <div class="category-list">
          <div
            v-for="item in categoryList"
            :key="item.key"
            class="category-item"
            :class="{ active: activeCategory === item.key }"
            @click="activeCategory = item.key"
          >
            <span>{{ item.label }}</span>
            <span class="count">{{ item.count }}</span>
          </div>
        </div>
      </el-card>

      <el-card class="list-card" shadow="never">
        <template #header>
          <div class="list-header">
            <div class="block-title">全部公告</div>
            <span>共 {{ filteredList.length }} 条公告</span>
          </div>
        </template>

        <el-empty v-if="filteredList.length === 0" description="暂无公告" />
        <div v-else class="notice-list">
          <div v-for="row in filteredList" :key="row.id" class="notice-item" @click="openDetail(row)">
            <div class="row-top">
              <div class="left">
                <el-tag size="small" type="info">{{ inferCategory(row).label }}</el-tag>
                <span class="notice-title">{{ normalizeTitle(row.title) }}</span>
              </div>
              <div class="right-actions">
                <el-tag round>公告</el-tag>
              </div>
            </div>
            <div class="notice-summary">{{ row.summary || '-' }}</div>
            <div class="row-meta">
              <span>{{ row.publisherName || '管理员' }}</span>
              <span>{{ row.createdAt || '-' }}</span>
            </div>
          </div>
        </div>
      </el-card>
    </div>

    <el-dialog v-model="publishVisible" title="发布系统公告" width="560px">
      <el-form :model="publishForm" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="publishForm.title" maxlength="80" show-word-limit placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="简述">
          <el-input v-model="publishForm.summary" maxlength="200" show-word-limit placeholder="请输入公告简述" />
        </el-form-item>
        <el-form-item label="内容">
          <el-input
            v-model="publishForm.content"
            type="textarea"
            :rows="6"
            maxlength="500"
            show-word-limit
            placeholder="请输入公告内容"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="publishVisible = false">取消</el-button>
        <el-button type="primary" :loading="publishing" @click="handlePublish">发布</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { Search } from '@element-plus/icons-vue'
import { announcementApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const router = useRouter()

const rawList = ref([])
const keyword = ref('')
const activeCategory = ref('ALL')
const publishVisible = ref(false)
const publishing = ref(false)
const publishForm = reactive({
  title: '',
  summary: '',
  content: ''
})

const categoryDefs = [
  { key: 'ALL', label: '全部公告' },
  { key: 'SYSTEM', label: '系统公告' },
  { key: 'ACTIVITY', label: '活动公告' },
  { key: 'ADMIN', label: '行政通知' },
  { key: 'DEVICE', label: '设备公告' },
  { key: 'GUIDE', label: '使用指南' },
  { key: 'POLICY', label: '政策法规' }
]

const normalizeTitle = (title) => title || ''

const getCategoryDef = (key) => categoryDefs.find(item => item.key === key) || categoryDefs[1]

const inferCategory = (row) => {
  const text = `${normalizeTitle(row.title)} ${row.content || ''}`
  if (/活动|培训|宣讲/.test(text)) return getCategoryDef('ACTIVITY')
  if (/行政|安排|通告|值班/.test(text)) return getCategoryDef('ADMIN')
  if (/设备|报修|维修|维护/.test(text)) return getCategoryDef('DEVICE')
  if (/指南|手册|帮助/.test(text)) return getCategoryDef('GUIDE')
  if (/政策|制度|规范|法规/.test(text)) return getCategoryDef('POLICY')
  return getCategoryDef('SYSTEM')
}

const searchedList = computed(() => {
  const text = keyword.value.trim().toLowerCase()
  if (!text) return rawList.value
  return rawList.value.filter(item => normalizeTitle(item.title).toLowerCase().includes(text))
})

const filteredList = computed(() => {
  if (activeCategory.value === 'ALL') {
    return searchedList.value
  }
  return searchedList.value.filter(item => inferCategory(item).key === activeCategory.value)
})

const categoryList = computed(() => {
  return categoryDefs.map(item => {
    const count = item.key === 'ALL'
      ? searchedList.value.length
      : searchedList.value.filter(row => inferCategory(row).key === item.key).length
    return {
      ...item,
      count
    }
  })
})

const loadData = async () => {
  try {
    const res = await announcementApi.list({ pageNum: 1, pageSize: 200, keyword: keyword.value.trim() || undefined })
    rawList.value = res.records || []
  } catch (error) {
    console.error(error)
  }
}

const doSearch = () => {
  activeCategory.value = 'ALL'
  loadData()
}

const openDetail = (row) => {
  router.push(`/announcements/${row.id}`)
}

const handlePublish = async () => {
  if (!publishForm.title.trim() || !publishForm.summary.trim() || !publishForm.content.trim()) {
    ElMessage.warning('请填写公告标题、简述和内容')
    return
  }
  publishing.value = true
  try {
    await announcementApi.publish({
      title: publishForm.title,
      summary: publishForm.summary,
      content: publishForm.content
    })
    ElMessage.success('公告发布成功')
    publishVisible.value = false
    publishForm.title = ''
    publishForm.summary = ''
    publishForm.content = ''
    loadData()
  } catch (error) {
    console.error(error)
  } finally {
    publishing.value = false
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.announcement-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  width: 100%;
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
}

.top-card,
.category-card,
.list-card {
  border: 1px solid #e5e7eb;
  border-radius: 10px;
}

.hero-wrap {
  border-radius: 16px;
  padding: 16px 18px;
  background: linear-gradient(120deg, var(--el-color-primary-light-9), var(--el-fill-color-light));
  border: 1px solid var(--el-border-color-lighter);
}

.hero-main h2 {
  margin: 0;
  color: var(--el-text-color-primary);
  font-size: 28px;
}

.hero-main p {
  margin: 8px 0 0;
  color: var(--el-text-color-secondary);
}

.search-wrap {
  display: flex;
  align-items: center;
  gap: 12px;
  justify-content: flex-end;
}

.search-input {
  width: 320px;
}

.content-grid {
  display: grid;
  grid-template-columns: 220px 1fr;
  gap: 14px;
}

.block-title {
  font-size: 20px;
  font-weight: 600;
  color: #111827;
}

.category-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.category-item {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 9px 12px;
  border-radius: 8px;
  color: #4b5563;
  cursor: pointer;
}

.category-item.active {
  background: #eff6ff;
  color: #2563eb;
  font-weight: 600;
}

.count {
  font-size: 12px;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  color: #6b7280;
}

.notice-list {
  display: flex;
  flex-direction: column;
}

.notice-item {
  border-bottom: 1px solid #f3f4f6;
  padding: 14px 0;
  cursor: pointer;
}

.notice-item:hover {
  background: #fafafa;
}

.notice-item:last-child {
  border-bottom: none;
}

.row-top {
  display: flex;
  justify-content: space-between;
  gap: 10px;
  align-items: center;
}

.row-top .left {
  display: flex;
  align-items: center;
  gap: 8px;
}

.notice-title {
  font-size: 20px;
  font-weight: 600;
  color: #1f2937;
}

.right-actions {
  display: flex;
  align-items: center;
  gap: 6px;
}

.notice-summary {
  color: #4b5563;
  margin: 8px 0;
  line-height: 1.8;
}

.row-meta {
  display: flex;
  gap: 16px;
  color: #9ca3af;
  font-size: 13px;
}

@media (max-width: 900px) {
  .search-wrap {
    flex-direction: column;
    align-items: stretch;
    width: 100%;
  }

  .search-input {
    width: 100%;
  }

  .content-grid {
    grid-template-columns: 1fr;
  }
}
</style>
