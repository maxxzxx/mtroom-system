<template>
  <div class="notification-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <h3>消息通知</h3>
          <el-button @click="handleReadAll">全部标记已读</el-button>
        </div>
      </template>

      <el-form :inline="true">
        <el-form-item label="类型">
          <el-select v-model="queryForm.noticeType" placeholder="全部" clearable style="width: 160px;">
            <el-option label="审批结果" value="APPROVAL_RESULT" />
            <el-option label="会议提醒" value="MEETING_REMINDER" />
            <el-option label="系统通知" value="SYSTEM" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryForm.isRead" placeholder="全部" clearable style="width: 120px;">
            <el-option label="未读" :value="0" />
            <el-option label="已读" :value="1" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" stripe>
        <el-table-column label="状态" width="80">
          <template #default="{ row }">
            <el-badge :is-dot="row.isRead === 0" type="danger" />
          </template>
        </el-table-column>
        <el-table-column prop="title" label="标题" />
        <el-table-column prop="content" label="内容" min-width="320" show-overflow-tooltip />
        <el-table-column prop="createdAt" label="时间" width="180" />
        <el-table-column label="操作" width="100">
          <template #default="{ row }">
            <el-button v-if="row.isRead === 0" link type="primary" @click="handleRead(row)">
              标记已读
            </el-button>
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

    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { notificationApi } from '@/api'

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  noticeType: '',
  isRead: null
})

const tableData = ref([])
const total = ref(0)

const loadData = async () => {
  try {
    const res = await notificationApi.list({ ...queryForm, isAnnouncement: false })
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const handleRead = async (row) => {
  try {
    await notificationApi.read(row.id)
    ElMessage.success('已标记为已读')
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const handleReadAll = async () => {
  try {
    await notificationApi.readAll()
    ElMessage.success('全部标记已读')
    loadData()
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadData()
})
</script>

<style scoped>
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}
</style>
