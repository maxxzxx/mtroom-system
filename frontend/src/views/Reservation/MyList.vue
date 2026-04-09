<template>
  <div class="my-reservations">
    <el-card>
      <template #header>
        <h3>我的预约</h3>
      </template>

      <el-form :inline="true">
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="全部" clearable style="width: 160px;">
            <el-option label="待审批" value="PENDING" />
            <el-option label="已通过" value="APPROVED" />
            <el-option label="已拒绝" value="REJECTED" />
            <el-option label="已取消" value="CANCELLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" stripe>
        <el-table-column prop="bookingNo" label="预约单号" />
        <el-table-column prop="topic" width="250" label="会议主题" />
        <el-table-column label="会议室" width="250" show-overflow-tooltip>
          <template #default="{ row }">
            {{ formatRoomText(row.roomId) }}
          </template>
        </el-table-column>
        <el-table-column label="预约时间">
          <template #default="{ row }">
            {{ row.bookingDate }} {{ formatTime(row.startTime) }}-{{ formatTime(row.endTime) }}
          </template>
        </el-table-column>
        <el-table-column prop="attendeeCount" label="参会人数" width="90" align="center" />
        <el-table-column prop="status" label="状态">
          <template #default="{ row }">
            <el-tag :type="statusTypeMap[row.status]">
              {{ statusMap[row.status] }}
            </el-tag>
            <el-tag v-if="row.checkinStatus === 'ONTIME'" type="success" style="margin-left: 6px;">已签到</el-tag>
            <el-tag v-if="row.checkinStatus === 'LATE'" type="warning" style="margin-left: 6px;">迟到签到</el-tag>
            <el-tag v-if="row.checkinStatus === 'ABSENT'" type="danger" style="margin-left: 6px;">未签到</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="200">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleViewDetail(row)">详情</el-button>
            <el-button
              v-if="row.status === 'APPROVED' && !row.checkinAt && row.checkinStatus !== 'ABSENT'"
              link
              type="success"
              @click="openCheckinDialog(row)"
            >签到</el-button>
            <el-button
              v-if="row.status === 'PENDING' || row.status === 'APPROVED'"
              link
              type="danger"
              @click="handleCancel(row)"
            >
              取消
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

    <el-dialog v-model="detailVisible" title="预约详情" width="500px">
      <el-descriptions :column="1" border>
        <el-descriptions-item label="预约单号">{{ detail.bookingNo }}</el-descriptions-item>
        <el-descriptions-item label="会议主题">{{ detail.topic }}</el-descriptions-item>
        <el-descriptions-item label="会议室">{{ formatRoomText(detail.roomId) }}</el-descriptions-item>
        <el-descriptions-item label="申请人">{{ detail.applicantName }}</el-descriptions-item>
        <el-descriptions-item label="联系方式">{{ detail.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="预约日期">{{ detail.bookingDate }}</el-descriptions-item>
        <el-descriptions-item label="时间段">
          {{ detail.startTime }} - {{ detail.endTime }}
        </el-descriptions-item>
        <el-descriptions-item label="参会人数">{{ detail.attendeeCount }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="statusTypeMap[detail.status]">{{ statusMap[detail.status] }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="会议说明">{{ detail.description || '-' }}</el-descriptions-item>
        <el-descriptions-item label="签到时间">{{ detail.checkinAt || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="checkinVisible" title="扫码签到" width="480px">
      <el-form label-width="90px">
        <el-form-item label="签到说明">
          <span style="color: #909399;">所有会议室共用同一个签到码；签到码每分钟自动刷新，可在免登录查看签到码页面查看</span>
        </el-form-item>
        <el-form-item label="签到码">
          <el-input
            v-model="checkinForm.checkinCode"
            placeholder="请输入或粘贴签到码"
            maxlength="10"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="checkinVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCheckinSubmit">确认签到</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { reservationApi, roomApi } from '@/api'

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  status: ''
})

const tableData = ref([])
const total = ref(0)
const roomMap = ref(new Map())

const statusMap = {
  PENDING: '待审批',
  APPROVED: '已通过',
  REJECTED: '已拒绝',
  CANCELLED: '已取消',
  FINISHED: '已完成'
}

const statusTypeMap = {
  PENDING: 'warning',
  APPROVED: 'success',
  REJECTED: 'danger',
  CANCELLED: 'info',
  FINISHED: ''
}

const detailVisible = ref(false)
const detail = ref({})
const checkinVisible = ref(false)
const currentReservation = ref(null)
const checkinForm = reactive({
  checkinCode: ''
})

const loadData = async () => {
  try {
    const res = await reservationApi.mine(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const loadRooms = async () => {
  try {
    const res = await roomApi.list({ pageNum: 1, pageSize: 500 })
    const records = res.records || []
    roomMap.value = new Map(records.map(item => [item.id, item]))
  } catch (error) {
    console.error(error)
  }
}

const formatRoomText = (roomId) => {
  if (!roomId) return '-'
  const room = roomMap.value.get(roomId)
  if (!room) return `会议室ID: ${roomId}`
  return `${room.roomName || ''} (${room.building || '-'}-${room.roomNo || '-'})`
}

const formatTime = (timeStr) => {
  if (!timeStr) return ''
  return String(timeStr).slice(0, 5)
}

const handleViewDetail = async (row) => {
  try {
    detail.value = await reservationApi.detail(row.id)
    detailVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

const handleCancel = async (row) => {
  const { value } = await ElMessageBox.prompt('请输入取消原因', '取消预约', {
    confirmButtonText: '确定',
    cancelButtonText: '取消'
  })
  try {
    await reservationApi.cancel(row.id, value)
    ElMessage.success('预约已取消')
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const openCheckinDialog = (row) => {
  currentReservation.value = row
  checkinForm.checkinCode = ''
  checkinVisible.value = true
}

const handleCheckinSubmit = async () => {
  if (!checkinForm.checkinCode) {
    ElMessage.warning('请先输入签到码')
    return
  }
  try {
    await reservationApi.checkin(currentReservation.value.id, checkinForm.checkinCode)
    ElMessage.success('签到成功')
    checkinVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadRooms()
  loadData()
})
</script>
