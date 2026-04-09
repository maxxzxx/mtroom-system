<template>
  <div class="approval-list">
    <el-card>
      <template #header>
        <h3>会议审批</h3>
      </template>

      <el-form :inline="true">
        <el-form-item label="会议室">
          <el-select v-model="queryForm.roomId" clearable filterable placeholder="全部" style="width: 220px;">
            <el-option
              v-for="room in rooms"
              :key="room.id"
              :label="`${room.roomName} (${room.building}-${room.roomNo})`"
              :value="room.id"
            />
          </el-select>
        </el-form-item>
        <el-form-item label="日期">
          <el-date-picker
            v-model="queryForm.bookingDate"
            type="date"
            value-format="YYYY-MM-DD"
            placeholder="全部"
            clearable
            style="width: 160px;"
          />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="handleQuery">查询</el-button>
        </el-form-item>
      </el-form>

      <el-tabs v-model="activeTab" @tab-change="handleTabChange">
        <el-tab-pane label="待审批" name="pending" />
        <el-tab-pane label="已审批" name="approved" />
      </el-tabs>

      <el-table :data="tableData" stripe>
        <el-table-column prop="bookingNo" label="预约单号" />
        <el-table-column prop="topic" label="会议主题" />
        <el-table-column prop="applicantName" label="申请人" />
        <el-table-column label="预约时间">
          <template #default="{ row }">
            {{ row.bookingDate }} {{ row.startTime }}-{{ row.endTime }}
          </template>
        </el-table-column>
        <el-table-column prop="attendeeCount" label="参会人数" />
        <el-table-column v-if="activeTab === 'approved'" prop="status" label="审批结果" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 'APPROVED' ? 'success' : 'danger'">
              {{ row.status === 'APPROVED' ? '已通过' : '已拒绝' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column :width="activeTab === 'pending' ? 180 : 140" label="操作">
          <template #default="{ row }">
            <el-button link type="primary" @click="handleViewDetail(row)">详情</el-button>
            <template v-if="activeTab === 'pending'">
              <el-button link type="success" @click="handleApprove(row, 'APPROVED')">通过</el-button>
              <el-button link type="danger" @click="handleApprove(row, 'REJECTED')">拒绝</el-button>
            </template>
            <template v-else>
              <el-button v-if="row.status === 'APPROVED'" link type="warning" @click="openDeductDialog(row)">扣分</el-button>
            </template>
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
        <el-descriptions-item label="申请人">{{ detail.applicantName }}</el-descriptions-item>
        <el-descriptions-item label="联系方式">{{ detail.contactPhone }}</el-descriptions-item>
        <el-descriptions-item label="预约日期">{{ detail.bookingDate }}</el-descriptions-item>
        <el-descriptions-item label="时间段">
          {{ detail.startTime }} - {{ detail.endTime }}
        </el-descriptions-item>
        <el-descriptions-item label="参会人数">{{ detail.attendeeCount }}</el-descriptions-item>
        <el-descriptions-item label="签到时间">{{ detail.checkinAt || '-' }}</el-descriptions-item>
        <el-descriptions-item label="签到照片">
          <el-image
            v-if="detail.checkinPhoto"
            :src="detail.checkinPhoto"
            :preview-src-list="[detail.checkinPhoto]"
            fit="cover"
            style="width: 160px; height: 100px; border-radius: 4px;"
          />
          <span v-else>-</span>
        </el-descriptions-item>
        <el-descriptions-item label="会议说明">{{ detail.description || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>

    <el-dialog v-model="approvalVisible" :title="approvalTitle" width="400px">
      <el-form :model="approvalForm" ref="approvalFormRef" label-width="80px">
        <el-form-item label="审批意见">
          <el-input type="textarea" v-model="approvalForm.comment" :rows="4" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="approvalVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmitApproval">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="deductVisible" title="信用分扣减" width="480px">
      <el-form :model="deductForm" label-width="90px">
        <el-form-item label="扣分原因">
          <el-select v-model="deductForm.reasonType" placeholder="请选择" style="width: 100%;" @change="handleReasonChange">
            <el-option label="未签到（爽约）-3分" value="NO_SHOW" />
            <el-option label="超过签到时间签到-1分" value="LATE_CHECKIN" />
            <el-option label="超时占用-3分" value="OVERTIME_USE" />
            <el-option label="非预约人员使用-2分" value="UNAUTHORIZED_USER" />
            <el-option label="未预约/未审批使用-3分" value="UNAPPROVED_USE" />
            <el-option label="超人数使用-2分" value="OVER_CAPACITY" />
          </el-select>
        </el-form-item>
        <el-form-item label="扣分值">
          <el-input-number v-model="deductForm.points" :min="1" :max="5" />
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input type="textarea" v-model="deductForm.reasonDetail" :rows="3" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="deductVisible = false">取消</el-button>
        <el-button type="primary" @click="handleDeductSubmit">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { approvalApi, reservationApi, roomApi } from '@/api'

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  roomId: null,
  bookingDate: ''
})
const activeTab = ref('pending')
const rooms = ref([])

const tableData = ref([])
const total = ref(0)

const detailVisible = ref(false)
const detail = ref({})

const approvalVisible = ref(false)
const approvalTitle = ref('')
const approvalForm = ref({
  reservationId: null,
  decision: '',
  comment: ''
})
const approvalFormRef = ref()
const deductVisible = ref(false)
const deductForm = ref({
  reservationId: null,
  points: 3,
  reasonType: '',
  reasonDetail: ''
})

const deductRuleMap = {
  NO_SHOW: 3,
  LATE_CHECKIN: 1,
  OVERTIME_USE: 3,
  UNAUTHORIZED_USER: 2,
  UNAPPROVED_USE: 3,
  OVER_CAPACITY: 2
}

const loadData = async () => {
  try {
    const res = activeTab.value === 'pending'
      ? await approvalApi.pending(queryForm)
      : await reservationApi.list({ ...queryForm, status: 'APPROVED' })
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const loadRooms = async () => {
  try {
    const res = await roomApi.list({ pageNum: 1, pageSize: 200 })
    rooms.value = res.records || []
  } catch (error) {
    console.error(error)
  }
}

const handleQuery = () => {
  queryForm.pageNum = 1
  loadData()
}

const handleTabChange = () => {
  queryForm.pageNum = 1
  loadData()
}

const handleViewDetail = async (row) => {
  try {
    detail.value = await reservationApi.detail(row.id)
    detailVisible.value = true
  } catch (error) {
    console.error(error)
  }
}

const handleApprove = (row, decision) => {
  approvalForm.value = {
    reservationId: row.id,
    decision,
    comment: ''
  }
  approvalTitle.value = decision === 'APPROVED' ? '审批通过' : '审批拒绝'
  approvalVisible.value = true
}

const handleSubmitApproval = async () => {
  try {
    await approvalApi.approve(approvalForm.value)
    ElMessage.success('审批成功')
    approvalVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const openDeductDialog = (row) => {
  deductForm.value = {
    reservationId: row.id,
    points: 3,
    reasonType: 'NO_SHOW',
    reasonDetail: ''
  }
  deductVisible.value = true
}

const handleReasonChange = (reasonType) => {
  deductForm.value.points = deductRuleMap[reasonType] || deductForm.value.points
}

const handleDeductSubmit = async () => {
  if (!deductForm.value.reasonType) {
    ElMessage.warning('请选择扣分原因')
    return
  }
  try {
    await approvalApi.deductCredit(deductForm.value)
    ElMessage.success('扣分成功')
    deductVisible.value = false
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
