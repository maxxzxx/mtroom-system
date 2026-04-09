<template>
  <div class="forum-page">
    <div class="hero-wrap">
      <div class="hero-main">
        <h2>会议室交流论坛</h2>
        <p>分享会议室使用经验，交流预订技巧，共同优化会议室管理</p>
      </div>
      <div class="hero-metrics">
        <div class="metric-card">
          <span class="metric-label">帖子数</span>
          <span class="metric-value">{{ forumStats.postCount }}</span>
        </div>
        <div class="metric-card">
          <span class="metric-label">总点赞数</span>
          <span class="metric-value">{{ forumStats.likeCount }}</span>
        </div>
        <div class="metric-card">
          <span class="metric-label">收藏数</span>
          <span class="metric-value">{{ forumStats.favoriteCount }}</span>
        </div>
        <div class="metric-card">
          <span class="metric-label">总浏览数</span>
          <span class="metric-value">{{ forumStats.viewCount }}</span>
        </div>
      </div>
    </div>

    <el-card class="forum-toolbar-card">
      <div class="forum-toolbar">
        <el-input
          v-model="queryForm.keyword"
          class="search-input"
          placeholder="搜索帖子标题或内容"
          clearable
          @keyup.enter="loadData"
        >
          <template #prefix>
            <el-icon><Search /></el-icon>
          </template>
        </el-input>
        <div class="toolbar-actions">
          <el-button type="primary" round @click="loadData">
            <el-icon><Search /></el-icon>
            搜索帖子
          </el-button>
          <el-button type="success" round @click="createVisible = true">
            <el-icon><EditPen /></el-icon>
            发布新帖子
          </el-button>
        </div>
      </div>
    </el-card>

    <el-card>
      <template #header>
        <div class="list-header">
          <div class="left">
            <el-icon><Document /></el-icon>
            <span>论坛帖子（共 {{ total }} 条）</span>
          </div>
          <span class="right">按发布时间排序</span>
        </div>
      </template>

      <el-row :gutter="16" v-if="postList.length > 0">
        <el-col :xs="24" :sm="12" :lg="8" v-for="item in postList" :key="item.id">
          <div class="post-card" @click="openDetail(item)">
            <div class="post-title">
              <el-tag v-if="item.isTop === 1" type="danger" size="small" style="margin-right: 6px;">置顶</el-tag>
              {{ item.title }}
            </div>
            <div class="post-content">{{ formatContent(item.content) }}</div>

            <div class="post-meta">
              <div class="author-time">
                <el-avatar :size="24">{{ (item.authorName || 'U').slice(0, 1) }}</el-avatar>
                <span>{{ item.authorName || '-' }}</span>
                <span class="time">{{ item.createdAt || '-' }}</span>
              </div>
            </div>

            <div class="post-footer">
              <span>💬 评论 {{ item.commentCount || 0 }}</span>
              <span>👁 浏览 {{ item.viewCount || 0 }}</span>
              <span class="action-item" @click.stop="handleFavorite(item)">
                {{ item.favorited ? '⭐ 已收藏' : '☆ 收藏' }} {{ item.favoriteCount || 0 }}
              </span>
              <span class="action-item" @click.stop="handleLike(item)">
                {{ item.liked ? '👍 已赞' : '👍 点赞' }} {{ item.likeCount || 0 }}
              </span>
            </div>
          </div>
        </el-col>
      </el-row>

      <el-empty v-else description="暂无帖子，快来发布第一条内容吧" />

      <el-pagination
        v-model:current-page="queryForm.pageNum"
        v-model:page-size="queryForm.pageSize"
        :total="total"
        @current-change="loadData"
        layout="total, prev, pager, next"
        style="margin-top: 20px; justify-content: center;"
      />
    </el-card>

    <el-dialog v-model="createVisible" title="发布帖子" width="620px">
      <el-form :model="createForm" label-width="80px">
        <el-form-item label="标题">
          <el-input v-model="createForm.title" maxlength="100" show-word-limit />
        </el-form-item>
        <el-form-item label="内容">
          <el-input v-model="createForm.content" type="textarea" :rows="6" maxlength="2000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="creating" @click="handleCreate">发布</el-button>
      </template>
    </el-dialog>

  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { forumApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const router = useRouter()

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: ''
})

const postList = ref([])
const total = ref(0)
const forumStats = reactive({
  postCount: 0,
  likeCount: 0,
  favoriteCount: 0,
  viewCount: 0
})

const createVisible = ref(false)
const creating = ref(false)
const createForm = reactive({
  title: '',
  content: ''
})

const loadData = async () => {
  try {
    const res = await forumApi.posts(queryForm)
    postList.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const loadForumStats = async () => {
  try {
    const res = await forumApi.posts({ pageNum: 1, pageSize: 1000 })
    const records = res.records || []
    forumStats.postCount = Number(res.total || records.length || 0)
    forumStats.likeCount = records.reduce((sum, item) => sum + Number(item.likeCount || 0), 0)
    forumStats.favoriteCount = records.reduce((sum, item) => sum + Number(item.favoriteCount || 0), 0)
    forumStats.viewCount = records.reduce((sum, item) => sum + Number(item.viewCount || 0), 0)
  } catch (error) {
    console.error(error)
  }
}

const formatContent = (content) => {
  if (!content) return ''
  const text = content.replace(/\s+/g, ' ').trim()
  return text.length > 70 ? `${text.slice(0, 70)}...` : text
}

const handleCreate = async () => {
  if (!createForm.title.trim() || !createForm.content.trim()) {
    ElMessage.warning('请填写帖子标题和内容')
    return
  }
  creating.value = true
  try {
    await forumApi.createPost(createForm)
    ElMessage.success('发布成功')
    createVisible.value = false
    createForm.title = ''
    createForm.content = ''
    loadData()
    loadForumStats()
  } catch (error) {
    console.error(error)
  } finally {
    creating.value = false
  }
}

const openDetail = (row) => {
  if (!row?.id) return
  router.push(`/forum/${row.id}`)
}

const syncPostCardCounts = (post) => {
  if (!post?.id) return
  const target = postList.value.find(item => item.id === post.id)
  if (target) {
    target.viewCount = post.viewCount || 0
    target.commentCount = post.commentCount || 0
    target.likeCount = post.likeCount || 0
    target.favoriteCount = post.favoriteCount || 0
    target.liked = !!post.liked
    target.favorited = !!post.favorited
  }
}

const applyInteractResult = (post, result) => {
  if (!post || !result) return
  post.likeCount = result.likeCount || 0
  post.favoriteCount = result.favoriteCount || 0
  post.liked = !!result.liked
  post.favorited = !!result.favorited
  const target = postList.value.find(item => item.id === post.id)
  if (target && target !== post) {
    target.likeCount = post.likeCount
    target.favoriteCount = post.favoriteCount
    target.liked = post.liked
    target.favorited = post.favorited
  }
}

const handleLike = async (post) => {
  if (!post?.id) return
  try {
    const res = await forumApi.toggleLike(post.id)
    applyInteractResult(post, res)
    loadForumStats()
  } catch (error) {
    console.error(error)
  }
}

const handleFavorite = async (post) => {
  if (!post?.id) return
  try {
    const res = await forumApi.toggleFavorite(post.id)
    applyInteractResult(post, res)
    loadForumStats()
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadData()
  loadForumStats()
})
</script>

<style scoped>
.forum-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
  max-width: 1260px;
  width: 100%;
  margin: 0 auto;
  padding: 0 10px;
}

.hero-wrap {
  border-radius: 16px;
  padding: 16px 18px;
  background: linear-gradient(120deg, var(--el-color-primary-light-9), var(--el-fill-color-light));
  border: 1px solid var(--el-border-color-lighter);
  display: flex;
  gap: 16px;
  justify-content: space-between;
  align-items: stretch;
}

.hero-main h2 {
    font-size: 26px;
  margin: 0;
  color: var(--el-text-color-primary);
}

.hero-main p {
  margin: 8px 0 0;
  color: var(--el-text-color-secondary);
}

.hero-metrics {
  display: grid;
  grid-template-columns: repeat(4, minmax(120px, 1fr));
  gap: 10px;
  min-width: 560px;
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
  font-size: 24px;
  font-weight: 700;
}

.forum-toolbar {
  display: flex;
  justify-content: space-between;
  gap: 12px;
  align-items: center;
}

.search-input {
  max-width: 340px;
}

.toolbar-actions {
  display: flex;
  gap: 10px;
}

.list-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.list-header .left {
  display: flex;
  align-items: center;
  gap: 6px;
  font-weight: 600;
}

.list-header .right {
  color: #9ca3af;
  font-size: 13px;
}

.post-card {
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  padding: 14px;
  margin-bottom: 16px;
  background: #fff;
  transition: all 0.2s;
  cursor: pointer;
}

.post-card:hover {
  box-shadow: 0 8px 20px rgba(37, 99, 235, 0.08);
  border-color: #bfdbfe;
}

.post-title {
  font-weight: 700;
  color: #1f2937;
  font-size: 18px;
  margin-bottom: 10px;
  min-height: 52px;
}

.post-content {
  color: #6b7280;
  min-height: 52px;
  line-height: 1.6;
  margin-bottom: 12px;
}

.post-meta {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
}

.author-time {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #4b5563;
  font-size: 13px;
}

.author-time .time {
  color: #9ca3af;
}

.post-footer {
  border-top: 1px solid #f3f4f6;
  padding-top: 8px;
  display: flex;
  gap: 10px;
  color: #9ca3af;
  font-size: 12px;
  flex-wrap: wrap;
}

.action-item {
  color: #2563eb;
}

.action-item:hover {
  text-decoration: underline;
}

.post-meta {
  display: flex;
  justify-content: space-between;
  color: #6b7280;
  margin-bottom: 10px;
}

@media (max-width: 1024px) {
  .hero-wrap {
    flex-direction: column;
  }

  .hero-metrics {
    min-width: 0;
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
