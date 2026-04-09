<template>
  <div class="room-repair-list">
    <el-card>
      <template #header>
        <h3>报修审批</h3>
      </template>

      <el-form :inline="true">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="会议室/报修人/问题类型" clearable style="width: 240px;" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="全部" clearable style="width: 160px;">
            <el-option label="待处理" value="PENDING" />
            <el-option label="处理中" value="PROCESSING" />
            <el-option label="已完成" value="RESOLVED" />
            <el-option label="已驳回" value="REJECTED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" stripe>
        <el-table-column prop="roomName" label="会议室" min-width="140" />
        <el-table-column prop="reporterName" label="报修人" width="100" />
        <el-table-column prop="contactPhone" label="联系电话" width="120" />
        <el-table-column prop="issueType" label="问题类型" width="140" />
        <el-table-column prop="description" label="报修说明" min-width="220" show-overflow-tooltip />
        <el-table-column prop="status" label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="statusTypeMap[row.status] || 'info'">{{ statusMap[row.status] || row.status }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="handledByName" label="处理人" width="100">
          <template #default="{ row }">
            {{ row.handledByName || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="handledAt" label="处理时间" width="180">
          <template #default="{ row }">
            {{ row.handledAt || '-' }}
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button link type="primary" @click="openHandleDialog(row)">处理</el-button>
            <el-button link type="info" @click="viewRemark(row)">查看说明</el-button>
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

      <el-dialog v-model="handleDialogVisible" title="报修处理" width="520px">
        <el-form :model="handleForm" label-width="90px">
          <el-form-item label="会议室">
            <el-input :model-value="currentRepair?.roomName || ''" disabled />
          </el-form-item>
          <el-form-item label="处理状态">
            <el-select v-model="handleForm.status" placeholder="请选择" style="width: 100%;">
              <el-option label="待处理" value="PENDING" />
              <el-option label="处理中" value="PROCESSING" />
              <el-option label="已完成" value="RESOLVED" />
              <el-option label="已驳回" value="REJECTED" />
            </el-select>
          </el-form-item>
          <el-form-item label="处理说明">
            <el-input type="textarea" v-model="handleForm.handleRemark" :rows="4" maxlength="300" show-word-limit />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="handleDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleSubmit">确定</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roomRepairApi } from '@/api'

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: ''
})

const tableData = ref([])
const total = ref(0)
const handleDialogVisible = ref(false)
const currentRepair = ref(null)
const handleForm = reactive({
  status: 'PROCESSING',
  handleRemark: ''
})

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
    const res = await roomRepairApi.list(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const openHandleDialog = (row) => {
  currentRepair.value = row
  handleForm.status = row.status || 'PROCESSING'
  handleForm.handleRemark = row.handleRemark || ''
  handleDialogVisible.value = true
}

const handleSubmit = async () => {
  if (!handleForm.status) {
    ElMessage.warning('请选择处理状态')
    return
  }
  try {
    await roomRepairApi.handle(currentRepair.value.id, handleForm)
    ElMessage.success('处理成功')
    handleDialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const viewRemark = async (row) => {
  await ElMessageBox.alert(
    `<div style="line-height: 1.8; text-align: left;">
      <p><strong>报修说明：</strong>${row.description || '-'}</p>
      <p><strong>处理说明：</strong>${row.handleRemark || '-'}</p>
    </div>`,
    '报修详情',
    { dangerouslyUseHTMLString: true }
  )
}

onMounted(() => {
  loadData()
})
</script>