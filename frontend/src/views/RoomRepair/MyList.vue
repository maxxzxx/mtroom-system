<template>
  <div class="my-room-repair-list">
    <el-card>
      <template #header>
        <h3>我的报修</h3>
      </template>

      <el-form :inline="true">
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="全部" clearable style="width: 160px;">
            <el-option label="待处理" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已完成" value="RESOLVED" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" stripe>
        <el-table-column prop="roomName" label="会议室" min-width="140" />
        <el-table-column prop="issueType" label="问题类型" width="140" />
        <el-table-column prop="description" label="报修说明" min-width="220" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusTypeMap[row.status] || 'info'">{{ statusMap[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handleRemark" label="处理说明" min-width="220" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.handleRemark || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="handledByName" label="处理人" width="100">
          <template #default="{ row }">
            {{ row.handledByName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="createdAt" label="提交时间" width="180" />
        <el-table-column prop="handledAt" label="处理时间" width="180">
          <template #default="{ row }">
            {{ row.handledAt || '-' }}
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
import { onMounted, reactive, ref } from 'vue'
import { roomRepairApi } from '@/api'

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  status: ''
})

const tableData = ref([])
const total = ref(0)

const statusMap = {
  PENDING: '待处理',
  PROCESSING: '处理中',
  RESOLVED: '已完成',
  REJECTED: '已驳回'
}

const statusTypeMap = {
  PENDING: 'warning',
  PROCESSING: 'primary',
  RESOLVED: 'success',
  REJECTED: 'danger'
}

const loadData = async () => {
  try {
    const res = await roomRepairApi.mine(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const handleQuery = () => {
  queryForm.pageNum = 1
  loadData()
}

onMounted(() => {
  loadData()
})
</script>