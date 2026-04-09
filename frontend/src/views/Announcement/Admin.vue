<template>
  <div class="announcement-admin-page">
    <el-card>
      <template #header>
        <h3>公告管理</h3>
      </template>

      <el-form :inline="true">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="标题/内容" clearable style="width: 260px;" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" stripe>
        <el-table-column prop="id" label="ID" width="80" />
        <el-table-column prop="title" label="标题" min-width="240" show-overflow-tooltip>
          <template #default="{ row }">
            <el-tag v-if="row.isTop === 1" size="small" type="danger" style="margin-right: 6px;">置顶</el-tag>
            {{ normalizeTitle(row.title) }}
          </template>
        </el-table-column>
        <el-table-column prop="summary" label="简述" min-width="260" show-overflow-tooltip />
        <el-table-column prop="content" label="内容" min-width="360" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="发布时间" width="180" />
        <el-table-column label="操作" width="300">
          <template #default="{ row }">
            <el-button link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="handleSetTop(row)">{{ row.isTop === 1 ? '取消置顶' : '置顶' }}</el-button>
            <el-button link type="success" @click="handleRemindAll(row)">提醒所有人</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="queryForm.pageNum"
        v-model:page-size="queryForm.pageSize"
        :total="total"
        @current-change="loadData"
        layout="total, prev, pager, next"
        style="margin-top: 20px; justify-content: center;"
      />

      <el-dialog v-model="editVisible" title="编辑公告" width="560px">
        <el-form :model="editForm" label-width="80px">
          <el-form-item label="标题">
            <el-input v-model="editForm.title" maxlength="80" show-word-limit />
          </el-form-item>
          <el-form-item label="简述">
            <el-input v-model="editForm.summary" maxlength="200" show-word-limit />
          </el-form-item>
          <el-form-item label="内容">
            <el-input v-model="editForm.content" type="textarea" :rows="6" maxlength="500" show-word-limit />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="editVisible = false">取消</el-button>
          <el-button type="primary" :loading="saving" @click="handleSaveEdit">保存</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { announcementApi } from '@/api'

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: ''
})

const tableData = ref([])
const total = ref(0)
const editVisible = ref(false)
const saving = ref(false)
const editForm = reactive({
  id: null,
  title: '',
  summary: '',
  content: ''
})

const normalizeTitle = (title) => {
  if (!title) return ''
  return title
}

const loadData = async () => {
  try {
    const res = await announcementApi.adminList(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const openEdit = (row) => {
  editForm.id = row.id
  editForm.title = row.title || ''
  editForm.summary = row.summary || ''
  editForm.content = row.content || ''
  editVisible.value = true
}

const handleSaveEdit = async () => {
  if (!editForm.title.trim() || !editForm.summary.trim() || !editForm.content.trim()) {
    ElMessage.warning('请填写标题、简述和内容')
    return
  }
  saving.value = true
  try {
    await announcementApi.adminUpdate(editForm.id, {
      title: editForm.title,
      summary: editForm.summary,
      content: editForm.content
    })
    ElMessage.success('保存成功')
    editVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}

const handleSetTop = async (row) => {
  try {
    await announcementApi.adminSetTop(row.id, row.isTop !== 1)
    ElMessage.success(row.isTop === 1 ? '已取消置顶' : '已置顶')
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const handleRemindAll = async (row) => {
  await ElMessageBox.confirm(`确认提醒所有人查看《${row.title}》？`, '提示', { type: 'warning' })
  try {
    const res = await announcementApi.adminRemindAll(row.id)
    ElMessage.success(`提醒已发送，覆盖 ${res.sentCount || 0} 人`)
  } catch (error) {
    console.error(error)
  }
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm('确认删除该公告？删除后所有用户将不可见。', '提示', { type: 'warning' })
  try {
    await announcementApi.adminDelete(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadData()
})
</script>
