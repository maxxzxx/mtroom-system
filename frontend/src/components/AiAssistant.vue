<template>
  <div class="ai-assistant">
    <!-- AI 助手按钮 -->
    <div
      v-if="!isOpen"
      class="ai-button"
      @click="toggleAssistant"
      title="打开 AI 助手"
    >
      <svg width="24" height="24" viewBox="0 0 24 24" fill="currentColor">
        <path d="M12 2C6.48 2 2 6.48 2 12s4.48 10 10 10 10-4.48 10-10S17.52 2 12 2zm0 18c-4.41 0-8-3.59-8-8s3.59-8 8-8 8 3.59 8 8-3.59 8-8 8zm-5-9h10v2H7z"/>
      </svg>
    </div>

    <!-- AI 助手面板 -->
    <div v-if="isOpen" class="ai-panel">
      <div class="ai-header">
        <h3>AI 助手</h3>
        <button class="close-btn" @click="toggleAssistant">×</button>
      </div>

      <div class="ai-messages">
        <div
          v-for="msg in messages"
          :key="msg.id"
          :class="['message', msg.type]"
        >
          <div class="message-avatar">
            {{ msg.type === 'user' ? '我' : 'AI' }}
          </div>
          <div class="message-content">{{ msg.content }}</div>
        </div>
        <div v-if="loading" class="message ai">
          <div class="message-avatar">AI</div>
          <div class="typing-indicator">
            <span></span><span></span><span></span>
          </div>
        </div>
        <div ref="messagesEnd"></div>
      </div>

      <div class="ai-input-area">
        <div class="command-tips">
          <span>试试：</span>
          <button @click="fillExample('帮我订明天下午3点A101开会2小时')">一句话预约</button>
          <button @click="fillExample('我今天有几个会议？')">查询我的会议</button>
          <button @click="fillExample('明天下午有哪些空会议室？')">查询空闲会议室</button>
        </div>

        <div class="reserve-helper">
          <div class="reserve-title">AI预约助手</div>
          <div class="reserve-grid">
            <input v-model="reserveForm.topic" class="reserve-input" placeholder="会议主题" />
            <input v-model="reserveForm.contactPhone" class="reserve-input" placeholder="联系电话" />
            <input v-model="reserveForm.bookingDate" class="reserve-input" type="date" />
            <input v-model="reserveForm.attendeeCount" class="reserve-input" type="number" min="1" placeholder="参会人数" />
            <input v-model="reserveForm.startTime" class="reserve-input" type="time" />
            <input v-model="reserveForm.endTime" class="reserve-input" type="time" />
            <input v-model="reserveForm.building" class="reserve-input reserve-span" placeholder="楼栋偏好（可选）" />
          </div>
          <button class="reserve-btn" :disabled="reserveLoading" @click="handleRecommendReservation">智能推荐会议室</button>

          <div v-if="recommendOptions.length > 0" class="reserve-options">
            <div v-for="item in recommendOptions" :key="item.roomId" class="option-card">
              <div class="option-title">{{ item.roomName }}（{{ item.roomCode }}）</div>
              <div class="option-meta">{{ item.building }}-{{ item.roomNo }} · 容量 {{ item.capacity }} 人</div>
              <button class="option-book-btn" :disabled="reserveLoading" @click="handleConfirmReservation(item)">一键预约</button>
            </div>
          </div>
        </div>

        <textarea
          v-model="inputMessage"
          placeholder="输入您的问题..."
          @keyup.enter.ctrl="sendMessage"
          class="message-input"
        ></textarea>
        <button
          @click="sendMessage"
          :disabled="!inputMessage.trim() || loading"
          class="send-btn"
        >
          发送
        </button>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { aiApi, reservationApi, roomApi, userApi } from '@/api'

const isOpen = ref(false)
const messages = ref([])
const inputMessage = ref('')
const loading = ref(false)
const conversationId = ref(null)
const messagesEnd = ref(null)
const reserveLoading = ref(false)
const recommendOptions = ref([])
const userProfile = ref({})
const reserveForm = ref({
  topic: '',
  contactPhone: '',
  bookingDate: '',
  startTime: '',
  endTime: '',
  attendeeCount: 1,
  building: ''
})

let messageId = 0

const toggleAssistant = () => {
  isOpen.value = !isOpen.value
  if (isOpen.value && !conversationId.value) {
    conversationId.value = generateConversationId()
    addSystemMessage('您好！我是 AI 助手，有什么我可以帮助您的吗？')
    loadUserProfile()
  }
  if (isOpen.value) {
    nextTick(() => {
      scrollToBottom()
    })
  }
}

const generateConversationId = () => {
  return `conv_${Date.now()}_${Math.random().toString(36).substr(2, 9)}`
}

const addSystemMessage = (content) => {
  messages.value.push({
    id: messageId++,
    type: 'ai',
    content: content
  })
  scrollToBottom()
}

const sendMessage = async () => {
  if (!inputMessage.value.trim()) {
    ElMessage.warning('请输入内容')
    return
  }

  const userMsg = inputMessage.value.trim()
  messages.value.push({
    id: messageId++,
    type: 'user',
    content: userMsg
  })

  inputMessage.value = ''
  loading.value = true

  try {
    const commandResult = await handleNaturalCommand(userMsg)
    if (commandResult.handled) {
      messages.value.push({
        id: messageId++,
        type: 'ai',
        content: commandResult.message
      })
      scrollToBottom()
      return
    }

    const response = await aiApi.chat({
      message: userMsg,
      conversationId: conversationId.value
    })

    messages.value.push({
      id: messageId++,
      type: 'ai',
      content: response.message
    })

    scrollToBottom()
  } catch (error) {
    ElMessage.error('AI 响应失败，请稍后重试')
    console.error('AI API 错误:', error)
  } finally {
    loading.value = false
  }
}

const fillExample = (text) => {
  inputMessage.value = text
}

const loadUserProfile = async () => {
  try {
    const profile = await userApi.myProfile()
    userProfile.value = profile || {}
    if (!reserveForm.value.contactPhone && profile?.phone) {
      reserveForm.value.contactPhone = profile.phone
    }
  } catch (error) {
    console.error(error)
  }
}

const handleNaturalCommand = async (text) => {
  const reserveIntent = parseReserveIntent(text)
  if (reserveIntent) {
    return handleSmartReservation(reserveIntent)
  }

  const queryIntent = parseQueryIntent(text)
  if (queryIntent) {
    return handleSmartQuery(queryIntent)
  }

  return { handled: false, message: '' }
}

const parseReserveIntent = (text) => {
  if (!/(订|预约|预定)/.test(text)) return null
  const bookingDate = resolveDateByText(text)
  const startTime = resolveStartTimeByText(text)
  const durationMinutes = resolveDurationMinutesByText(text)
  const endTime = startTime && durationMinutes ? addMinutes(startTime, durationMinutes) : ''
  const roomCode = resolveRoomCodeByText(text)
  const attendeeCount = resolveAttendeeByText(text)
  const topic = resolveTopicByText(text)
  const building = resolveBuildingByText(text)
  return {
    bookingDate,
    startTime,
    endTime,
    durationMinutes,
    roomCode,
    attendeeCount,
    topic,
    building
  }
}

const handleSmartReservation = async (intent) => {
  if (!intent.bookingDate || !intent.startTime || !intent.endTime) {
    return {
      handled: true,
      message: '我已经识别到您要预约，但时间信息不完整。请补充日期/时间，例如：帮我订明天下午3点A101开会2小时。'
    }
  }

  reserveForm.value.bookingDate = intent.bookingDate
  reserveForm.value.startTime = intent.startTime.slice(0, 5)
  reserveForm.value.endTime = intent.endTime.slice(0, 5)
  reserveForm.value.attendeeCount = intent.attendeeCount
  reserveForm.value.building = intent.building || ''
  reserveForm.value.topic = intent.topic || reserveForm.value.topic || '会议讨论'
  reserveForm.value.contactPhone = reserveForm.value.contactPhone || userProfile.value?.phone || ''

  if (!reserveForm.value.contactPhone) {
    return {
      handled: true,
      message: '已为您解析预约信息，但缺少联系电话。请先在 AI 预约助手中补充联系电话后再发送一次。'
    }
  }

  if (intent.roomCode) {
    const room = await findRoomByCode(intent.roomCode)
    if (!room) {
      return {
        handled: true,
        message: `未找到会议室 ${intent.roomCode}，已为您切换到智能推荐模式。`
      }
    }

    const occupied = await reservationApi.getOccupiedTimes(room.id, intent.bookingDate)
    if (isConflictBySlots(occupied || [], intent.startTime, intent.endTime)) {
      const recommendRes = await aiApi.recommendReservation({
        bookingDate: intent.bookingDate,
        startTime: intent.startTime,
        endTime: intent.endTime,
        attendeeCount: intent.attendeeCount,
        building: intent.building || ''
      })
      recommendOptions.value = recommendRes.options || []
      const nextRange = calculateNextRoomRange(occupied || [], intent.endTime, intent.durationMinutes)
      const sameTimeText = recommendOptions.value.length
        ? recommendOptions.value.map(item => `${item.roomCode}(${item.roomName})`).join('、')
        : '暂无'
      return {
        handled: true,
        message: `${room.roomCode} ${intent.startTime.slice(0, 5)}-${intent.endTime.slice(0, 5)} 已被占用，建议：\n1) 同时间可用会议室：${sameTimeText}\n2) 同会议室可改为：${nextRange.start} - ${nextRange.end}`
      }
    }

    const confirmRes = await aiApi.confirmReservation({
      topic: reserveForm.value.topic,
      contactPhone: reserveForm.value.contactPhone,
      roomId: room.id,
      bookingDate: intent.bookingDate,
      startTime: intent.startTime,
      endTime: intent.endTime,
      attendeeCount: intent.attendeeCount,
      description: `AI一句话预约：${room.roomName}`
    })
    recommendOptions.value = []
    return {
      handled: true,
      message: `已为您完成预约：${room.roomCode} ${intent.bookingDate} ${intent.startTime.slice(0, 5)}-${intent.endTime.slice(0, 5)}，预约ID：${confirmRes.id}。`
    }
  }

  const recommendRes = await aiApi.recommendReservation({
    bookingDate: intent.bookingDate,
    startTime: intent.startTime,
    endTime: intent.endTime,
    attendeeCount: intent.attendeeCount,
    building: intent.building || ''
  })
  recommendOptions.value = recommendRes.options || []

  if (!recommendOptions.value.length) {
    return {
      handled: true,
      message: `${intent.bookingDate} ${intent.startTime.slice(0, 5)}-${intent.endTime.slice(0, 5)} 暂无可用会议室，建议换时间后重试。`
    }
  }

  const best = recommendOptions.value[0]
  const confirmRes = await aiApi.confirmReservation({
    topic: reserveForm.value.topic,
    contactPhone: reserveForm.value.contactPhone,
    roomId: best.roomId,
    bookingDate: intent.bookingDate,
    startTime: intent.startTime,
    endTime: intent.endTime,
    attendeeCount: intent.attendeeCount,
    description: `AI自动推荐预约：${best.roomName}`
  })
  recommendOptions.value = recommendOptions.value.slice(1)
  return {
    handled: true,
    message: `已自动为您预约 ${best.roomCode}（${best.roomName}），时间 ${intent.startTime.slice(0, 5)}-${intent.endTime.slice(0, 5)}，预约ID：${confirmRes.id}。`
  }
}

const parseQueryIntent = (text) => {
  if (/今天.*(几个|多少).*(会议|预约)|我今天有几个会议/.test(text)) {
    return { type: 'my-today-count' }
  }
  if (/明天.*下午.*空.*会议室/.test(text)) {
    return { type: 'available-rooms', date: resolveDateByText('明天'), startTime: '13:00:00', endTime: '18:00:00' }
  }
  if (/下周[一二三四五六日天].*空闲情况/.test(text)) {
    const date = resolveDateByText(text)
    const building = resolveBuildingByText(text)
    return { type: 'building-availability', date, building }
  }
  return null
}

const handleSmartQuery = async (intent) => {
  if (intent.type === 'my-today-count') {
    const today = resolveDateByText('今天')
    const mine = await reservationApi.mine({ pageNum: 1, pageSize: 200 })
    const records = mine.records || []
    const count = records.filter(item => item.bookingDate === today && ['PENDING', 'APPROVED'].includes(item.status)).length
    return { handled: true, message: `您今天共有 ${count} 个会议（待审批+已通过）。` }
  }

  if (intent.type === 'available-rooms') {
    const rooms = await getAvailableRooms(intent.date, intent.startTime, intent.endTime, '')
    const text = rooms.length
      ? rooms.slice(0, 8).map(item => `${item.roomCode}(${item.roomName})`).join('、')
      : '暂无可用会议室'
    return {
      handled: true,
      message: `${intent.date} 下午可用会议室：${text}`
    }
  }

  if (intent.type === 'building-availability') {
    const rooms = await roomApi.list({ pageNum: 1, pageSize: 100, status: 'AVAILABLE', keyword: intent.building || undefined })
    const records = (rooms.records || []).filter(item => !intent.building || String(item.building || '').includes(intent.building))
    if (!records.length) {
      return { handled: true, message: `${intent.date} 未找到${intent.building || ''}相关会议室。` }
    }
    const result = []
    for (const room of records.slice(0, 6)) {
      const slots = await reservationApi.getOccupiedTimes(room.id, intent.date)
      const free = calculateFreeRanges(slots || [], '08:00:00', '22:00:00')
      result.push(`${room.roomCode}：${free.slice(0, 2).join('、') || '几乎已满'}`)
    }
    return { handled: true, message: `${intent.date} ${intent.building || ''}空闲情况：\n${result.join('\n')}` }
  }

  return { handled: false, message: '' }
}

const findRoomByCode = async (roomCode) => {
  const res = await roomApi.list({ pageNum: 1, pageSize: 100, keyword: roomCode })
  const records = res.records || []
  return records.find(item => String(item.roomCode || '').toUpperCase() === String(roomCode).toUpperCase()) || null
}

const getAvailableRooms = async (date, startTime, endTime, building) => {
  const roomRes = await roomApi.list({ pageNum: 1, pageSize: 100, status: 'AVAILABLE', keyword: building || undefined })
  const records = roomRes.records || []
  const available = []
  for (const room of records) {
    const occupied = await reservationApi.getOccupiedTimes(room.id, date)
    if (!isConflictBySlots(occupied || [], startTime, endTime)) {
      available.push(room)
    }
  }
  return available
}

const calculateNextRoomRange = (occupiedSlots, requestedEnd, durationMinutes) => {
  const slots = [...occupiedSlots].sort((a, b) => a.startTime.localeCompare(b.startTime))
  let candidate = timeToMinutes(requestedEnd)
  let moved = true
  while (moved) {
    moved = false
    for (const slot of slots) {
      const start = timeToMinutes(slot.startTime)
      const end = timeToMinutes(slot.endTime)
      if (candidate >= start && candidate < end) {
        candidate = end
        moved = true
      }
    }
  }
  const endMinutes = candidate + durationMinutes
  return {
    start: minutesToTime(candidate),
    end: minutesToTime(endMinutes)
  }
}

const calculateFreeRanges = (occupiedSlots, dayStart, dayEnd) => {
  const sorted = [...occupiedSlots].sort((a, b) => a.startTime.localeCompare(b.startTime))
  const ranges = []
  let cursor = timeToMinutes(dayStart)
  const max = timeToMinutes(dayEnd)
  for (const slot of sorted) {
    const start = timeToMinutes(slot.startTime)
    const end = timeToMinutes(slot.endTime)
    if (start > cursor) {
      ranges.push(`${minutesToTime(cursor)}-${minutesToTime(start)}`)
    }
    cursor = Math.max(cursor, end)
  }
  if (cursor < max) {
    ranges.push(`${minutesToTime(cursor)}-${minutesToTime(max)}`)
  }
  return ranges
}

const isConflictBySlots = (slots, startTime, endTime) => {
  return slots.some(slot => !(endTime <= slot.startTime || startTime >= slot.endTime))
}

const resolveDateByText = (text) => {
  const now = new Date()
  const pick = new Date(now)
  if (/后天/.test(text)) pick.setDate(now.getDate() + 2)
  else if (/明天/.test(text)) pick.setDate(now.getDate() + 1)
  else if (/今天/.test(text)) pick.setDate(now.getDate())
  else {
    const m = text.match(/下周([一二三四五六日天])/)
    if (m) {
      const map = { 一: 1, 二: 2, 三: 3, 四: 4, 五: 5, 六: 6, 日: 7, 天: 7 }
      const target = map[m[1]]
      const current = now.getDay() === 0 ? 7 : now.getDay()
      const delta = 7 - current + target
      pick.setDate(now.getDate() + delta)
    }
  }
  return `${pick.getFullYear()}-${String(pick.getMonth() + 1).padStart(2, '0')}-${String(pick.getDate()).padStart(2, '0')}`
}

const resolveStartTimeByText = (text) => {
  const timeMatch = text.match(/(\d{1,2})(?:[:点时](\d{1,2})?)?\s*(?:分|)/)
  if (!timeMatch) return ''
  let hour = Number(timeMatch[1])
  const minute = Number(timeMatch[2] || 0)
  if (/下午|晚上/.test(text) && hour < 12) hour += 12
  if (/中午/.test(text) && hour < 11) hour += 12
  return `${String(hour).padStart(2, '0')}:${String(minute).padStart(2, '0')}:00`
}

const resolveDurationMinutesByText = (text) => {
  if (/半小时/.test(text)) return 30
  const hourMatch = text.match(/(\d+(?:\.\d+)?)\s*小时/)
  if (hourMatch) return Math.max(30, Math.round(Number(hourMatch[1]) * 60))
  const minuteMatch = text.match(/(\d+)\s*分钟/)
  if (minuteMatch) return Math.max(30, Number(minuteMatch[1]))
  return 120
}

const resolveRoomCodeByText = (text) => {
  const match = text.match(/([A-Za-z]\d{2,4})/)
  return match ? match[1].toUpperCase() : ''
}

const resolveAttendeeByText = (text) => {
  const match = text.match(/(\d+)\s*人/)
  return match ? Number(match[1]) : 8
}

const resolveBuildingByText = (text) => {
  const match = text.match(/([A-Za-z0-9一二三四五六七八九十]+栋)/)
  return match ? match[1] : ''
}

const resolveTopicByText = (text) => {
  const topicByMeeting = text.match(/(?:预约|订|开)([^，。,]{2,20})(?:会|会议)/)
  if (topicByMeeting) return topicByMeeting[1] + '会'
  const topicByTitle = text.match(/主题[是为:：]?([^，。,]{2,20})/)
  if (topicByTitle) return topicByTitle[1]
  return ''
}

const addMinutes = (time, minutes) => {
  const total = timeToMinutes(time) + minutes
  return minutesToTime(total)
}

const timeToMinutes = (time) => {
  const [h, m] = String(time).split(':')
  return Number(h) * 60 + Number(m)
}

const minutesToTime = (minutes) => {
  const safe = Math.max(0, minutes)
  const h = Math.floor(safe / 60)
  const m = safe % 60
  return `${String(h).padStart(2, '0')}:${String(m).padStart(2, '0')}:00`
}

const handleRecommendReservation = async () => {
  if (!reserveForm.value.bookingDate || !reserveForm.value.startTime || !reserveForm.value.endTime || !reserveForm.value.attendeeCount) {
    ElMessage.warning('请先填写日期、时间和参会人数')
    return
  }
  reserveLoading.value = true
  try {
    const res = await aiApi.recommendReservation({
      bookingDate: reserveForm.value.bookingDate,
      startTime: normalizeTime(reserveForm.value.startTime),
      endTime: normalizeTime(reserveForm.value.endTime),
      attendeeCount: Number(reserveForm.value.attendeeCount),
      building: reserveForm.value.building || ''
    })
    recommendOptions.value = res.options || []
    ElMessage.success(res.message || '推荐完成')
  } catch (error) {
    console.error(error)
  } finally {
    reserveLoading.value = false
  }
}

const handleConfirmReservation = async (room) => {
  if (!reserveForm.value.topic || !reserveForm.value.contactPhone) {
    ElMessage.warning('请先填写会议主题和联系电话')
    return
  }
  try {
    await ElMessageBox.confirm(
      `请确认预约信息：\n会议室：${room.roomName}（${room.building}-${room.roomNo}）\n日期：${reserveForm.value.bookingDate}\n时间：${reserveForm.value.startTime} - ${reserveForm.value.endTime}\n人数：${reserveForm.value.attendeeCount}\n主题：${reserveForm.value.topic}`,
      '确认预约',
      {
        type: 'warning',
        confirmButtonText: '确认提交',
        cancelButtonText: '取消'
      }
    )
  } catch (e) {
    return
  }

  reserveLoading.value = true
  try {
    const res = await aiApi.confirmReservation({
      topic: reserveForm.value.topic,
      contactPhone: reserveForm.value.contactPhone,
      roomId: room.roomId,
      bookingDate: reserveForm.value.bookingDate,
      startTime: normalizeTime(reserveForm.value.startTime),
      endTime: normalizeTime(reserveForm.value.endTime),
      attendeeCount: Number(reserveForm.value.attendeeCount),
      description: `由AI助手推荐会议室：${room.roomName}`
    })
    ElMessage.success(`预约提交成功，单号ID：${res.id}`)
    addSystemMessage(`已帮您提交预约：${room.roomName}（${room.building}-${room.roomNo}），请前往“我的预约”查看审批状态。`)
    recommendOptions.value = []
  } catch (error) {
    console.error(error)
  } finally {
    reserveLoading.value = false
  }
}

const normalizeTime = (value) => {
  if (!value) return value
  return value.length === 5 ? `${value}:00` : value
}

const scrollToBottom = () => {
  nextTick(() => {
    if (messagesEnd.value) {
      messagesEnd.value.scrollIntoView({ behavior: 'smooth' })
    }
  })
}
</script>

<style scoped>
.ai-assistant {
  position: fixed;
  bottom: 20px;
  right: 20px;
  z-index: 1000;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, Oxygen, Ubuntu, Cantarell, sans-serif;
}

.ai-button {
  width: 72px;
  height: 72px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
  transition: all 0.3s ease;
}

.ai-button:hover {
  transform: scale(1.1);
  box-shadow: 0 6px 16px rgba(102, 126, 234, 0.6);
}

.ai-button svg {
  width: 30px;
  height: 30px;
}

.ai-panel {
  position: fixed;
  bottom: 116px;
  right: 20px;
  width: 460px;
  height: 620px;
  background: white;
  border-radius: 12px;
  box-shadow: 0 5px 30px rgba(0, 0, 0, 0.15);
  display: flex;
  flex-direction: column;
  animation: slideUp 0.3s ease;
}

@keyframes slideUp {
  from {
    opacity: 0;
    transform: translateY(20px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

.ai-header {
  padding: 16px;
  border-bottom: 1px solid #f0f0f0;
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.ai-header h3 {
  margin: 0;
  font-size: 16px;
  color: #333;
}

.close-btn {
  background: none;
  border: none;
  font-size: 24px;
  color: #999;
  cursor: pointer;
  padding: 0;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.close-btn:hover {
  color: #333;
}

.ai-messages {
  flex: 1;
  overflow-y: auto;
  padding: 16px;
  display: flex;
  flex-direction: column;
  gap: 12px;
  background: #fafafa;
}

.message {
  display: flex;
  gap: 8px;
  animation: fadeIn 0.3s ease;
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.message.user {
  justify-content: flex-end;
}

.message.user .message-avatar {
  order: 2;
}

.message.user .message-content {
  order: 1;
}

.message-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  flex-shrink: 0;
  font-weight: bold;
}

.message.user .message-avatar {
  background: #e0e0e0;
  color: #333;
}

.message-content {
  max-width: 250px;
  padding: 8px 12px;
  border-radius: 8px;
  word-wrap: break-word;
  line-height: 1.4;
}

.message.ai .message-content {
  background: white;
  color: #333;
  border: 1px solid #e0e0e0;
}

.message.user .message-content {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
}

.typing-indicator {
  display: flex;
  gap: 4px;
  padding: 8px 12px;
}

.typing-indicator span {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #999;
  animation: typing 1.4s infinite;
}

.typing-indicator span:nth-child(2) {
  animation-delay: 0.2s;
}

.typing-indicator span:nth-child(3) {
  animation-delay: 0.4s;
}

@keyframes typing {
  0%, 60%, 100% {
    opacity: 0.5;
  }
  30% {
    opacity: 1;
  }
}

.ai-input-area {
  padding: 12px;
  border-top: 1px solid #f0f0f0;
  background: white;
  display: flex;
  gap: 8px;
  flex-direction: column;
}

.command-tips {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  color: #64748b;
  font-size: 12px;
}

.command-tips button {
  border: 1px solid #dbeafe;
  background: #eff6ff;
  color: #2563eb;
  border-radius: 12px;
  padding: 3px 8px;
  font-size: 12px;
  cursor: pointer;
}

.reserve-helper {
  border: 1px solid #e5e7eb;
  border-radius: 8px;
  padding: 10px;
  background: #fafbff;
}

.reserve-title {
  font-size: 13px;
  font-weight: 600;
  color: #334155;
  margin-bottom: 8px;
}

.reserve-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 6px;
}

.reserve-input {
  border: 1px solid #d1d5db;
  border-radius: 6px;
  padding: 6px 8px;
  font-size: 12px;
}

.reserve-span {
  grid-column: span 2;
}

.reserve-btn {
  margin-top: 8px;
  width: 100%;
  border: none;
  border-radius: 6px;
  padding: 7px 10px;
  color: #fff;
  background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%);
  cursor: pointer;
  font-size: 12px;
}

.reserve-btn:disabled,
.option-book-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.reserve-options {
  margin-top: 8px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.option-card {
  border: 1px solid #e5e7eb;
  border-radius: 6px;
  padding: 8px;
  background: #fff;
}

.option-title {
  font-size: 12px;
  font-weight: 600;
  color: #1f2937;
}

.option-meta {
  margin-top: 4px;
  font-size: 12px;
  color: #6b7280;
}

.option-book-btn {
  margin-top: 6px;
  border: none;
  border-radius: 6px;
  padding: 5px 8px;
  color: #fff;
  background: #16a34a;
  cursor: pointer;
  font-size: 12px;
}

.message-input {
  flex: 1;
  border: 1px solid #ddd;
  border-radius: 6px;
  padding: 8px 12px;
  font-size: 14px;
  font-family: inherit;
  resize: vertical;
  min-height: 60px;
  max-height: 100px;
  transition: border-color 0.2s;
}

.message-input:focus {
  outline: none;
  border-color: #667eea;
  box-shadow: 0 0 0 2px rgba(102, 126, 234, 0.1);
}

.send-btn {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  border: none;
  border-radius: 6px;
  padding: 8px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s;
  font-weight: 500;
}

.send-btn:hover:not(:disabled) {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(102, 126, 234, 0.4);
}

.send-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
}

@media (max-width: 600px) {
  .ai-panel {
    width: calc(100vw - 40px);
    height: 68vh;
    bottom: 90px;
  }

  .message-content {
    max-width: calc(100vw - 100px);
  }
}
</style>
