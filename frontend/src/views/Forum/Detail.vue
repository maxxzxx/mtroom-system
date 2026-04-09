<template>
  <div class="forum-detail-page" v-loading="loading">
    <div class="topbar">
      <button class="nav-btn" @click="goBack">← 返回列表</button>
      <h2>{{ post?.title || '帖子详情' }}</h2>
    </div>

    <section class="post-panel" v-if="post">
      <div class="meta-row">
        <span>作者：{{ post.authorName || '-' }}</span>
        <span>发布时间：{{ post.createdAt || '-' }}</span>
      </div>
      <div class="stats-row">
        <span>👁 {{ post.viewCount || 0 }}</span>
        <span>💬 {{ comments.length }}</span>
        <button class="small-btn" @click="handleFavorite(post)">
          {{ post.favorited ? '取消收藏' : '收藏' }}（{{ post.favoriteCount || 0 }}）
        </button>
        <button class="small-btn primary" @click="handleLike(post)">
          {{ post.liked ? '取消点赞' : '点赞' }}（{{ post.likeCount || 0 }}）
        </button>
      </div>
      <article class="post-content">{{ post.content || '' }}</article>
    </section>

    <section class="comment-panel">
      <h3>评论区（{{ comments.length }}）</h3>
      <div v-if="comments.length === 0" class="empty">暂无评论</div>
      <div v-for="item in comments" :key="item.id" class="comment-item">
        <div class="comment-head">
          <div>
            <strong>{{ item.authorName }}</strong>
            <span v-if="item.replyToAuthorName" class="reply-tag">回复 @{{ item.replyToAuthorName }}</span>
          </div>
          <div class="actions">
            <span>{{ item.createdAt }}</span>
            <button class="link-btn" @click="startReply(item)">回复</button>
            <button v-if="userStore.hasPermission('forum.manage')" class="link-btn danger" @click="handleDeleteComment(item)">删除</button>
          </div>
        </div>
        <div class="comment-body">{{ item.content }}</div>
      </div>

      <div class="comment-form">
        <div v-if="commentForm.parentCommentId" class="reply-banner">
          正在回复 @{{ commentForm.replyToAuthorName }}
          <button class="link-btn" @click="cancelReply">取消回复</button>
        </div>
        <textarea
          v-model="commentForm.content"
          :placeholder="commentPlaceholder"
          class="comment-textarea"
          maxlength="1000"
          rows="4"
        ></textarea>
        <div class="comment-footer">
          <span>{{ commentForm.content.length }}/1000</span>
          <button class="small-btn primary" :disabled="commenting" @click="handleComment">
            {{ commenting ? '发布中...' : '发表评论' }}
          </button>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { forumApi } from '@/api'
import { useUserStore } from '@/stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const loading = ref(false)
const commenting = ref(false)
const post = ref(null)
const comments = ref([])

const commentForm = reactive({
  parentCommentId: null,
  replyToAuthorName: '',
  content: ''
})
const commentPlaceholder = ref('写下你的评论...')

const loadDetail = async () => {
  const id = route.params.id
  if (!id) return
  loading.value = true
  try {
    const res = await forumApi.detail(id)
    post.value = res.post || null
    comments.value = res.comments || []
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const applyInteractResult = (target, result) => {
  if (!target || !result) return
  target.likeCount = result.likeCount || 0
  target.favoriteCount = result.favoriteCount || 0
  target.liked = !!result.liked
  target.favorited = !!result.favorited
}

const handleLike = async (targetPost) => {
  if (!targetPost?.id) return
  try {
    const res = await forumApi.toggleLike(targetPost.id)
    applyInteractResult(targetPost, res)
  } catch (error) {
    console.error(error)
  }
}

const handleFavorite = async (targetPost) => {
  if (!targetPost?.id) return
  try {
    const res = await forumApi.toggleFavorite(targetPost.id)
    applyInteractResult(targetPost, res)
  } catch (error) {
    console.error(error)
  }
}

const startReply = (comment) => {
  commentForm.parentCommentId = comment.id
  commentForm.replyToAuthorName = comment.authorName
  commentPlaceholder.value = `回复 @${comment.authorName}...`
}

const cancelReply = () => {
  commentForm.parentCommentId = null
  commentForm.replyToAuthorName = ''
  commentPlaceholder.value = '写下你的评论...'
}

const handleComment = async () => {
  if (!post.value?.id) return
  if (!commentForm.content.trim()) {
    ElMessage.warning('请输入评论内容')
    return
  }
  commenting.value = true
  try {
    await forumApi.addComment(post.value.id, {
      content: commentForm.content,
      parentCommentId: commentForm.parentCommentId
    })
    ElMessage.success('评论成功')
    commentForm.parentCommentId = null
    commentForm.replyToAuthorName = ''
    commentForm.content = ''
    commentPlaceholder.value = '写下你的评论...'
    await loadDetail()
  } catch (error) {
    console.error(error)
  } finally {
    commenting.value = false
  }
}

const handleDeleteComment = async (comment) => {
  if (!comment?.id) return
  try {
    await ElMessageBox.confirm('确认删除该评论？删除后不可恢复。', '提示', { type: 'warning' })
    await forumApi.adminDeleteComment(comment.id)
    ElMessage.success('评论已删除')
    await loadDetail()
  } catch (error) {
    console.error(error)
  }
}

const goBack = () => {
  router.push('/forum')
}

onMounted(() => {
  loadDetail()
})
</script>

<style scoped>
.forum-detail-page {
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.topbar {
  display: flex;
  align-items: center;
  gap: 12px;
}

.topbar h2 {
  margin: 0;
  color: #1f2937;
}

.nav-btn,
.small-btn {
  border: 1px solid #d1d5db;
  background: #fff;
  color: #374151;
  border-radius: 8px;
  padding: 7px 12px;
  cursor: pointer;
}

.small-btn.primary {
  background: #2563eb;
  border-color: #2563eb;
  color: #fff;
}

.small-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.post-panel,
.comment-panel {
  border: 1px solid #e5e7eb;
  border-radius: 12px;
  background: #fff;
  padding: 14px;
}

.meta-row,
.stats-row {
  display: flex;
  align-items: center;
  gap: 12px;
  color: #6b7280;
  margin-bottom: 10px;
  flex-wrap: wrap;
}

.post-content {
  white-space: pre-wrap;
  line-height: 1.8;
  color: #1f2937;
  border: 1px solid #f1f5f9;
  border-radius: 10px;
  background: #fafafa;
  padding: 12px;
}

.comment-panel h3 {
  margin: 0 0 10px;
}

.empty {
  color: #9ca3af;
  text-align: center;
  padding: 14px;
  border: 1px dashed #cbd5e1;
  border-radius: 8px;
}

.comment-item {
  padding: 10px 0;
  border-bottom: 1px solid #f3f4f6;
}

.comment-head {
  display: flex;
  justify-content: space-between;
  color: #6b7280;
  margin-bottom: 6px;
}

.actions {
  display: flex;
  align-items: center;
  gap: 8px;
}

.link-btn {
  border: none;
  background: transparent;
  color: #2563eb;
  cursor: pointer;
  padding: 0;
}

.link-btn.danger {
  color: #dc2626;
}

.reply-tag {
  margin-left: 8px;
  color: #2563eb;
  font-size: 12px;
}

.comment-body {
  color: #111827;
  white-space: pre-wrap;
}

.comment-form {
  margin-top: 12px;
}

.reply-banner {
  margin-bottom: 8px;
  background: #eef2ff;
  border: 1px solid #c7d2fe;
  color: #3730a3;
  padding: 8px 10px;
  border-radius: 8px;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.comment-textarea {
  width: 100%;
  resize: vertical;
  border: 1px solid #d1d5db;
  border-radius: 10px;
  padding: 10px;
  font-size: 14px;
  outline: none;
}

.comment-textarea:focus {
  border-color: #60a5fa;
  box-shadow: 0 0 0 3px rgba(96, 165, 250, 0.18);
}

.comment-footer {
  margin-top: 8px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  color: #9ca3af;
  font-size: 12px;
}
</style>
