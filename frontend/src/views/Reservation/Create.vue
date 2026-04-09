<template>
  <div class="create-reservation">
    <el-card class="page-card" shadow="never">
      <template #header>
        <div class="page-header">
          <h3>会议室预约</h3>
          <p>请填写以下信息完成会议室预约</p>
        </div>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-position="top" class="reservation-form">
        <div class="top-info-grid">
          <div class="info-card">
            <div class="section-title">预约人信息</div>
            <div class="user-info-grid">
              <div class="info-item">
                <div class="label">用户名</div>
                <div class="value">{{ userProfile.username || '-' }}</div>
              </div>
              <div class="info-item">
                <div class="label">姓名</div>
                <div class="value">{{ userProfile.realName || '-' }}</div>
              </div>
              <el-form-item label="电话" prop="contactPhone" class="phone-item">
                <el-input v-model="form.contactPhone" placeholder="请输入联系电话" />
              </el-form-item>
            </div>
          </div>

          <div class="info-card">
            <div class="section-title">会议室信息</div>
            <div class="room-content-grid">
              <div class="room-left">
                <el-form-item label="会议室" prop="roomId">
                  <el-select v-model="form.roomId" placeholder="请选择会议室" style="width: 100%;" filterable>
                    <el-option
                      v-for="room in rooms"
                      :key="room.id"
                      :label="`${room.roomName} (${room.building}-${room.roomNo})`"
                      :value="room.id"
                      :disabled="room.status !== 'AVAILABLE'"
                    />
                  </el-select>
                </el-form-item>
              <div style="height: 16px;"></div>
                <div class="room-info-grid" v-if="selectedRoom">
                  <div class="info-item">
                    <div class="label">会议室号</div>
                    <div class="value">{{ selectedRoom.roomNo || '-' }}</div>
                  </div>
                  <div class="info-item">
                    <div class="label">会议规模</div>
                    <div class="value">{{ sizeText(selectedRoom.capacity) }}</div>
                  </div>
                </div>

                <el-form-item label="预约日期" prop="bookingDate">
                  <el-date-picker
                    v-model="form.bookingDate"
                    type="date"
                    placeholder="选择日期"
                    :disabled-date="disabledDate"
                    value-format="YYYY-MM-DD"
                    style="width: 100%;"
                  />
                </el-form-item>
              </div>

              <div class="room-right">
                <div v-if="selectedRoom?.imageUrl" class="room-image-wrap">
                  <el-image
                    :src="selectedRoom.imageUrl"
                    class="room-image"
                    fit="cover"
                    :preview-src-list="[selectedRoom.imageUrl]"
                    preview-teleported
                  />
                </div>
                <div v-else class="room-image-placeholder">请选择会议室查看图片</div>
              </div>
            </div>
          </div>
        </div>

        <div class="info-card">
          <div class="section-title">会议安排</div>
          <el-form-item label="会议主题" prop="topic">
            <el-input v-model="form.topic" placeholder="请输入会议主题" />
          </el-form-item>

          <el-form-item label="时间段" required>
            <div class="time-range-selector">
              <div class="time-hint">
                <span v-if="!form.roomId || !form.bookingDate" style="color: #909399;">
                  请先选择会议室和日期
                </span>
                <span v-else-if="occupiedSlots.length > 0">
                  已占用 {{ occupiedSlots.length }} 段
                </span>
                <span v-if="form.roomId && form.bookingDate && occupiedSlots.length > 0" class="time-legend">
                  <span class="legend-item"><i class="legend-dot occupied"></i>已占用</span>
                  <span class="legend-item"><i class="legend-dot boundary"></i>边界可选</span>
                  <span class="legend-item"><i class="legend-dot start"></i>开始</span>
                  <span class="legend-item"><i class="legend-dot end"></i>结束</span>
                </span>
                <span v-if="form.roomId && form.bookingDate">
                  <span v-if="!tempStartTime">请点击选择开始时间</span>
                  <span v-else-if="!tempEndTime">已选开始: {{ tempStartTime }}，请点击选择结束时间</span>
                  <span v-else class="selected-range">{{ tempStartTime }} - {{ tempEndTime }}</span>
                </span>
              </div>
              <div class="time-slots">
                <div
                  v-for="time in timeOptions"
                  :key="time"
                  :class="['time-slot', getTimeSlotClass(time)]"
                  @click="handleTimeClick(time)"
                >
                  {{ time.substring(0, 5) }}
                </div>
              </div>
            </div>
          </el-form-item>

          <el-form-item label="参会人数" prop="attendeeCount">
            <el-input-number v-model="form.attendeeCount" :min="1" />
          </el-form-item>

          <el-form-item label="会议说明">
            <el-input type="textarea" v-model="form.description" :rows="4" maxlength="500" show-word-limit />
          </el-form-item>

          <div class="action-row">
            <el-button type="primary" @click="handleSubmit" :loading="loading">提交预约</el-button>
            <el-button @click="$router.back()">返回</el-button>
          </div>
        </div>
      </el-form>

      <div class="footer-tip">提交后请等待管理员审核，审核结果将通过系统通知</div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted, watch } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { roomApi, reservationApi, userApi } from '@/api'

const router = useRouter()

// 生成时间选项：从06:00到22:00，每半小时一档
const generateTimeOptions = () => {
  const options = []
  for (let hour = 6; hour <= 22; hour++) {
    const h = hour.toString().padStart(2, '0')
    options.push(`${h}:00:00`)
    if (hour < 22) {
      options.push(`${h}:30:00`)
    }
  }
  return options
}

const timeOptions = generateTimeOptions()

const tempStartTime = ref('')
const tempEndTime = ref('')
const occupiedSlots = ref([]) // 已被占用的时间段

const form = ref({
  topic: '',
  contactPhone: '',
  roomId: null,
  bookingDate: '',
  startTime: '',
  endTime: '',
  attendeeCount: 1,
  description: ''
})

const formRef = ref()
const loading = ref(false)
const rooms = ref([])
const creditScore = ref(null)
const userProfile = ref({})

const validateEndTime = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请选择结束时间'))
  } else if (form.value.startTime && value <= form.value.startTime) {
    callback(new Error('结束时间必须大于开始时间'))
  } else {
    callback()
  }
}

const rules = {
  topic: [{ required: true, message: '请输入会议主题', trigger: 'blur' }],
  contactPhone: [{ required: true, message: '请输入联系方式', trigger: 'blur' }],
  roomId: [{ required: true, message: '请选择会议室', trigger: 'change' }],
  bookingDate: [{ required: true, message: '请选择预约日期', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [
    { required: true, message: '请选择结束时间', trigger: 'change' },
    { validator: validateEndTime, trigger: 'change' }
  ],
  attendeeCount: [{ required: true, message: '请输入参会人数', trigger: 'blur' }]
}

const disabledDate = (time) => {
  return time.getTime() < Date.now() - 8.64e7
}

// 检查时间段是否被占用
const isTimeOccupied = (time) => {
  return occupiedSlots.value.some(slot => {
    return time > slot.startTime && time < slot.endTime
  })
}

// 检查时间点是否是已占用时间段的边界（开始/结束）
const isBoundaryTime = (time) => {
  return occupiedSlots.value.some(slot => time === slot.startTime || time === slot.endTime)
}

// 检查时间段是否与已占用时间冲突
const hasConflict = (startTime, endTime) => {
  return occupiedSlots.value.some(slot => {
    // 两个时间段有交集就是冲突
    return (startTime < slot.endTime && endTime > slot.startTime)
  })
}

// 加载已被占用的时间段
const loadOccupiedTimes = async () => {
  if (!form.value.roomId || !form.value.bookingDate) {
    occupiedSlots.value = []
    return
  }
  
  try {
    const data = await reservationApi.getOccupiedTimes(form.value.roomId, form.value.bookingDate)
    occupiedSlots.value = data || []
  } catch (error) {
    console.error('加载已占用时间段失败:', error)
    occupiedSlots.value = []
  }
}

const loadCreditScore = async () => {
  try {
    const profile = await userApi.myProfile()
    userProfile.value = profile || {}
    if (!form.value.contactPhone && profile?.phone) {
      form.value.contactPhone = profile.phone
    }
    creditScore.value = profile.creditScore ?? 5
  } catch (error) {
    console.error('加载信用分失败:', error)
  }
}

const selectedRoom = ref(null)

watch(() => form.value.roomId, (roomId) => {
  selectedRoom.value = rooms.value.find(item => item.id === roomId) || null
})

const sizeText = (capacity) => {
  const cap = Number(capacity || 0)
  if (cap >= 20) return '大型'
  if (cap >= 10) return '中型'
  if (cap > 0) return '小型'
  return '-'
}

// 监听会议室和日期变化
watch(() => [form.value.roomId, form.value.bookingDate], () => {
  loadOccupiedTimes()
  // 重置时间选择
  tempStartTime.value = ''
  tempEndTime.value = ''
  form.value.startTime = ''
  form.value.endTime = ''
})

const handleTimeClick = (time) => {
  // 检查该时间点是否被占用
  if (isTimeOccupied(time)) {
    const slot = occupiedSlots.value.find(s => time > s.startTime && time < s.endTime)
    ElMessage.warning(`该时间段已被占用：${slot?.topic || '其他会议'}`)
    return
  }
  
  if (!tempStartTime.value) {
    // 第一次点击：选择开始时间
    tempStartTime.value = time
    tempEndTime.value = ''
    form.value.startTime = ''
    form.value.endTime = ''
  } else if (!tempEndTime.value) {
    // 第二次点击：选择结束时间
    if (time === tempStartTime.value) {
      tempStartTime.value = ''
      tempEndTime.value = ''
      form.value.startTime = ''
      form.value.endTime = ''
      return
    }

    if (time <= tempStartTime.value) {
      ElMessage.warning('结束时间必须大于开始时间，请重新选择')
      return
    }
    // 检查选择的时间段是否与已占用时间段冲突
    if (hasConflict(tempStartTime.value, time)) {
      ElMessage.warning('所选时间段与已有预约冲突，请重新选择')
      return
    }
    tempEndTime.value = time
    form.value.startTime = tempStartTime.value
    form.value.endTime = tempEndTime.value
  } else {
    // 已选择完整时间段，重新开始选择
    tempStartTime.value = time
    tempEndTime.value = ''
    form.value.startTime = ''
    form.value.endTime = ''
  }
}

const handleSubmit = async () => {
  if (creditScore.value !== null && creditScore.value <= 0) {
    ElMessage.error('当前信用分为0，暂不可预约，请等待系统每周恢复信用分后再操作')
    return
  }

  await formRef.value.validate()
  loading.value = true
  try {
    await reservationApi.create(form.value)
    ElMessage.success('预约提交成功')
    router.push('/reservations')
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const getTimeSlotClass = (time) => {
  // 已被占用的时间段
  if (isTimeOccupied(time)) {
    return 'occupied'
  }

  // 已选开始/结束时间优先显示选中态
  if (time === tempStartTime.value) {
    return 'start-time'
  }

  if (tempEndTime.value && time === tempEndTime.value) {
    return 'end-time'
  }

  // 与已占用时间段起止相同的时间点（可选，橙色提示）
  if (isBoundaryTime(time)) {
    return 'boundary-time'
  }
  
  if (!tempStartTime.value) return ''
  
  if (tempEndTime.value) {
    if (time > tempStartTime.value && time < tempEndTime.value) {
      return 'in-range'
    }
  } else {
    // 只选了开始时间，高亮可选的结束时间（排除会冲突的）
    if (time > tempStartTime.value && !hasConflict(tempStartTime.value, time)) {
      return 'selectable'
    }
  }
  
  return ''
}

const loadRooms = async () => {
  try {
    const res = await roomApi.list({ pageNum: 1, pageSize: 100, status: 'AVAILABLE' })
    rooms.value = res.records || []
    selectedRoom.value = rooms.value.find(item => item.id === form.value.roomId) || null
  } catch (error) {
    console.error(error)
  }
}

onMounted(() => {
  loadCreditScore()
  loadRooms()
})
</script>
<style scoped>
.create-reservation {
  width: 100%;
  max-width: 1260px;
  margin: 0 auto;
  padding: 0 10px;
}

.page-card {
  border-radius: 12px;
}

.page-header h3 {
  margin: 0;
  font-size: 26px;
  color: #1f2937;
}

.page-header p {
  margin: 8px 0 0;
  color: #6b7280;
}

.reservation-form {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.top-info-grid {
  display: grid;
  grid-template-columns: minmax(0, 0.9fr) minmax(0, 1.35fr);
  gap: 14px;
}

.info-card {
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  padding: 20px;
  background: #fafafa;
}

.section-title {
  font-size: 24px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 16px;
}

.room-info-grid,
.user-info-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 14px;
  margin-bottom: 12px;
}

.phone-item {
  grid-column: 1 / -1;
}

.user-info-grid :deep(.el-form-item),
.room-left :deep(.el-form-item) {
  margin-bottom: 0;
}

.room-content-grid {
  display: grid;
  grid-template-columns: minmax(0, 1fr) 320px;
  gap: 16px;
  align-items: start;
}

.room-image-wrap {
  margin-bottom: 0;
}

.room-image {
  width: 100%;
  max-width: 320px;
  height: 220px;
  border-radius: 10px;
  border: 1px solid #e5e7eb;
}

.room-image-placeholder {
  width: 100%;
  max-width: 320px;
  height: 220px;
  border-radius: 10px;
  border: 1px dashed #cbd5e1;
  background: #f8fafc;
  color: #94a3b8;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 13px;
}

.info-item .label {
  color: #64748b;
  margin-bottom: 4px;
}

.info-item .value {
  color: #1f2937;
  font-weight: 600;
}

.time-range-selector {
  width: 100%;
}

.time-hint {
  margin-bottom: 12px;
  padding: 8px 12px;
  background-color: #f0f9ff;
  border-radius: 4px;
  color: #409eff;
  font-size: 14px;
}

.time-legend {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  margin-left: 8px;
  color: #606266;
  font-size: 12px;
}

.legend-item {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.legend-dot {
  width: 10px;
  height: 10px;
  border-radius: 2px;
  border: 1px solid transparent;
  box-sizing: border-box;
}

.legend-dot.occupied {
  background-color: #f5f5f5;
  border-color: #dcdfe6;
}

.legend-dot.boundary {
  background-color: #fff;
  border-color: #e6a23c;
}

.legend-dot.start {
  background-color: #409eff;
  border-color: #409eff;
}

.legend-dot.end {
  background-color: #67c23a;
  border-color: #67c23a;
}

.time-hint .selected-range {
  font-weight: 600;
  color: #67c23a;
}

.time-slots {
  display: grid;
  grid-template-columns: repeat(6, 1fr);
  gap: 8px;
}

.time-slot {
  padding: 10px;
  text-align: center;
  border: 1px solid #dcdfe6;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.3s;
  font-size: 13px;
  background-color: #fff;
}

.time-slot:hover {
  border-color: #409eff;
  background-color: #ecf5ff;
}

.time-slot.start-time {
  background-color: #409eff;
  color: white;
  border-color: #409eff;
  font-weight: 600;
}

.time-slot.end-time {
  background-color: #67c23a;
  color: white;
  border-color: #67c23a;
  font-weight: 600;
}

.time-slot.in-range {
  background-color: #b3d8ff;
  border-color: #409eff;
  color: #409eff;
}

.time-slot.selectable {
  border-color: #67c23a;
  background-color: #f0f9ff;
}

.time-slot.occupied {
  background-color: #f5f5f5;
  color: #909399;
  border-color: #dcdfe6;
  cursor: not-allowed;
  text-decoration: line-through;
}

.time-slot.occupied:hover {
  background-color: #f5f5f5;
  border-color: #dcdfe6;
}

.time-slot.boundary-time {
  border-color: #e6a23c;
  background-color: #fff;
  color: #e6a23c;
}

.time-slot.boundary-time:hover {
  border-color: #e6a23c;
  background-color: #fff;
}

.action-row {
  display: flex;
  justify-content: center;
  gap: 14px;
  margin-top: 16px;
}

.footer-tip {
  margin-top: 16px;
  border: 1px solid #dbeafe;
  background: #eff6ff;
  color: #64748b;
  border-radius: 8px;
  padding: 14px;
  text-align: center;
}

@media (max-width: 900px) {
  .page-header h3 {
    font-size: 28px;
  }

  .top-info-grid {
    grid-template-columns: 1fr;
  }

  .room-content-grid {
    grid-template-columns: 1fr;
  }

  .room-info-grid,
  .user-info-grid {
    grid-template-columns: 1fr;
  }

  .room-image,
  .room-image-placeholder {
    max-width: 100%;
  }
}
</style>