<template>
  <div class="user-list">
    <el-card>
      <template #header>
        <h3>用户管理</h3>
      </template>

      <el-form :inline="true">
        <el-form-item label="用户名">
          <el-input v-model="queryForm.username" placeholder="请输入用户名" clearable style="width: 200px;" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="全部" clearable style="width: 160px;">
            <el-option label="正常" value="ACTIVE" />
            <el-option label="禁用" value="DISABLED" />
            <el-option label="已拉黑" value="BLACKLISTED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" stripe>
        <el-table-column prop="username" label="用户名" />
        <el-table-column prop="realName" label="真实姓名" />
        <el-table-column prop="phone" label="手机号" />
        <el-table-column prop="email" label="邮箱" />
        <el-table-column prop="userType" label="用户类型">
          <template #default="{ row }">
            {{ userTypeMap[row.userType] }}
          </template>
        </el-table-column>
        <el-table-column label="角色" width="120">
          <template #default="{ row }">
            {{ getRoleText(row) }}
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态">
          <template #default="{ row }">
            <el-tag :type="statusTypeMap[row.status] || 'info'">
              {{ statusTextMap[row.status] || row.status }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="bannedUntil" label="封禁至" width="180">
          <template #default="{ row }">
            {{ row.bannedUntil || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="banReason" label="拉黑理由" width="160" show-overflow-tooltip>
          <template #default="{ row }">
            {{ row.banReason || '-' }}
          </template>
        </el-table-column>
        <el-table-column prop="creditScore" label="信用分" width="90" />
        <el-table-column prop="lastLoginAt" label="最后登录" width="180" />
        <el-table-column label="操作" width="420">
          <template #default="{ row }">
            <el-button
              link
              type="primary"
              :disabled="!canEditUser(row)"
              @click="openEditDialog(row)"
            >编辑用户</el-button>
            <template v-if="userStore.hasRole('ADMIN')">
            <el-button link type="success" @click="openAddDialog(row)">加分</el-button>
            <el-button link type="danger" @click="openDeductDialog(row)">扣分</el-button>
            <el-button
              v-if="row.status !== 'BLACKLISTED'"
              link
              type="warning"
              @click="openBlacklistDialog(row)"
            >拉黑</el-button>
            <template v-else>
              <el-button link type="warning" @click="openBlacklistDialog(row)">调整封禁</el-button>
              <el-button link type="success" @click="handleUnblacklist(row)">解封</el-button>
            </template>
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

      <el-dialog v-model="editDialogVisible" title="编辑用户" width="520px">
        <el-form :model="editForm" label-width="100px">
          <el-form-item label="真实姓名">
            <el-input v-model="editForm.realName" placeholder="请输入真实姓名" />
          </el-form-item>
          <el-form-item label="手机号">
            <el-input v-model="editForm.phone" placeholder="请输入手机号" />
          </el-form-item>
          <el-form-item label="邮箱">
            <el-input v-model="editForm.email" placeholder="请输入邮箱" />
          </el-form-item>
          <el-form-item label="重置密码">
            <el-input v-model="editForm.newPassword" type="password" show-password placeholder="不修改请留空（至少6位）" />
          </el-form-item>
          <el-form-item v-if="userStore.hasRole('ADMIN')" label="用户类型">
            <el-select v-model="editForm.userType" style="width: 100%;">
              <el-option label="学生" value="STUDENT" />
              <el-option label="教师" value="TEACHER" />
              <el-option label="职工" value="STAFF" />
              <el-option label="管理员" value="ADMIN" />
            </el-select>
          </el-form-item>
          <el-form-item v-if="userStore.hasRole('ADMIN')" label="用户角色">
            <el-select v-model="editForm.roleCode" style="width: 100%;">
              <el-option
                v-for="role in roleOptions"
                :key="role.id"
                :label="role.roleName"
                :value="role.roleCode"
              />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleEditSubmit">保存</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="blacklistDialogVisible" :title="blacklistDialogTitle" width="500px">
        <el-form :model="blacklistForm" label-width="100px">
          <el-form-item label="封禁时长">
            <div class="quick-time-buttons">
              <el-button size="small" @click="setQuickTime(7)">7天</el-button>
              <el-button size="small" @click="setQuickTime(30)">30天</el-button>
              <el-button size="small" @click="setQuickTime(180)">180天</el-button>
              <el-button size="small" @click="setQuickTime(365)">365天</el-button>
              <el-button size="small" @click="setQuickTime(-1)">永久</el-button>
            </div>
          </el-form-item>
          <el-form-item label="封禁截止">
            <el-date-picker
              v-model="blacklistForm.bannedUntil"
              type="datetime"
              value-format="YYYY-MM-DD HH:mm:ss"
              placeholder="请选择封禁截止时间"
              style="width: 100%;"
            />
          </el-form-item>
          <el-form-item label="拉黑理由">
            <el-select
              v-model="blacklistForm.reason"
              placeholder="请选择或输入理由"
              filterable
              allow-create
              style="width: 100%;"
            >
              <el-option label="违规发布不当内容" value="违规发布不当内容" />
              <el-option label="恶意占用会议室资源" value="恶意占用会议室资源" />
              <el-option label="多次爽约未取消" value="多次爽约未取消" />
              <el-option label="损坏会议室设备" value="损坏会议室设备" />
              <el-option label="其他违规行为" value="其他违规行为" />
            </el-select>
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="blacklistDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleBlacklistSubmit">确定</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="deductDialogVisible" title="用户扣分" width="480px">
        <el-form :model="deductForm" label-width="90px">
          <el-form-item label="扣分原因">
            <el-select v-model="deductForm.reasonType" placeholder="请选择" style="width: 100%;" @change="handleDeductReasonChange">
              <el-option label="未签到（爽约）-3分" value="NO_SHOW" />
              <el-option label="超过签到时间签到-1分" value="LATE_CHECKIN" />
              <el-option label="超时占用-3分" value="OVERTIME_USE" />
              <el-option label="非预约人员使用-2分" value="UNAUTHORIZED_USER" />
              <el-option label="未预约/未审批使用-3分" value="UNAPPROVED_USE" />
              <el-option label="超人数使用-2分" value="OVER_CAPACITY" />
              <el-option label="其他" value="OTHER" />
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
          <el-button @click="deductDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleDeductSubmit">确定</el-button>
        </template>
      </el-dialog>

      <el-dialog v-model="addDialogVisible" title="用户加分" width="480px">
        <el-form :model="addForm" label-width="90px">
          <el-form-item label="加分原因">
            <el-select v-model="addForm.reasonType" placeholder="请选择" style="width: 100%;" @change="handleAddReasonChange">
              <el-option label="良好守约 +1分" value="GOOD_CREDIT" />
              <el-option label="积极配合管理 +1分" value="ACTIVE_COOPERATION" />
              <el-option label="特殊奖励 +2分" value="SPECIAL_REWARD" />
              <el-option label="其他" value="OTHER" />
            </el-select>
          </el-form-item>
          <el-form-item label="加分值">
            <el-input-number v-model="addForm.points" :min="1" :max="5" />
          </el-form-item>
          <el-form-item label="补充说明">
            <el-input type="textarea" v-model="addForm.reasonDetail" :rows="3" />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="addDialogVisible = false">取消</el-button>
          <el-button type="primary" @click="handleAddSubmit">确定</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { userApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  username: '',
  status: ''
})

const tableData = ref([])
const total = ref(0)
const roleOptions = ref([])
const blacklistDialogVisible = ref(false)
const blacklistDialogTitle = ref('')
const deductDialogVisible = ref(false)
const addDialogVisible = ref(false)
const editDialogVisible = ref(false)
const currentUser = ref(null)
const editForm = reactive({
  realName: '',
  phone: '',
  email: '',
  newPassword: '',
  userType: '',
  roleCode: 'USER'
})
const blacklistForm = reactive({
  bannedUntil: '',
  reason: ''
})
const deductForm = reactive({
  points: 3,
  reasonType: 'NO_SHOW',
  reasonDetail: ''
})
const addForm = reactive({
  points: 1,
  reasonType: 'GOOD_CREDIT',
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

const addRuleMap = {
  GOOD_CREDIT: 1,
  ACTIVE_COOPERATION: 1,
  SPECIAL_REWARD: 2
}

const userTypeMap = {
  STUDENT: '学生',
  TEACHER: '教师',
  STAFF: '职工',
  ADMIN: '管理员'
}

const roleMap = {
  USER: '普通用户',
  APPROVER: '审批人员',
  ADMIN: '管理员'
}

const getRoleText = (row) => {
  const roleCode = (row.roles && row.roles[0]) || 'USER'
  const role = roleOptions.value.find(item => item.roleCode === roleCode)
  if (role?.roleName) return role.roleName
  return roleMap[roleCode] || roleCode
}

const loadRoleOptions = async () => {
  if (!userStore.hasRole('ADMIN')) return
  try {
    const res = await userApi.roles()
    roleOptions.value = Array.isArray(res) ? res : []
  } catch (error) {
    console.error(error)
  }
}

const statusTextMap = {
  ACTIVE: '正常',
  DISABLED: '禁用',
  BLACKLISTED: '已拉黑'
}

const statusTypeMap = {
  ACTIVE: 'success',
  DISABLED: 'danger',
  BLACKLISTED: 'warning'
}

const loadData = async () => {
  try {
    const res = await userApi.list(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const openBlacklistDialog = (row) => {
  currentUser.value = row
  blacklistDialogTitle.value = row.status === 'BLACKLISTED' ? '调整封禁时间' : '拉黑用户'
  blacklistForm.bannedUntil = row.bannedUntil || ''
  blacklistForm.reason = row.banReason || ''
  blacklistDialogVisible.value = true
}

const openEditDialog = (row) => {
  currentUser.value = row
  editForm.realName = row.realName || ''
  editForm.phone = row.phone || ''
  editForm.email = row.email || ''
  editForm.newPassword = ''
  editForm.userType = row.userType || ''
  editForm.roleCode = (row.roles && row.roles.length > 0) ? row.roles[0] : 'USER'
  editDialogVisible.value = true
}

const handleEditSubmit = async () => {
  if (!editForm.realName) {
    ElMessage.warning('请输入真实姓名')
    return
  }
  if (editForm.newPassword && editForm.newPassword.length < 6) {
    ElMessage.warning('新密码长度不能小于6位')
    return
  }
  try {
    const payload = {
      realName: editForm.realName,
      phone: editForm.phone,
      email: editForm.email,
      newPassword: editForm.newPassword || null,
      userType: editForm.userType
    }
    if (userStore.hasRole('ADMIN')) {
      payload.roleCode = editForm.roleCode
    }
    await userApi.updateUser(currentUser.value.id, payload)
    ElMessage.success('更新成功')
    editDialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const setQuickTime = (days) => {
  const now = new Date()
  if (days === -1) {
    // 永久：设置为100年后
    const future = new Date(now.getFullYear() + 100, now.getMonth(), now.getDate(), 23, 59, 59)
    blacklistForm.bannedUntil = formatDateTime(future)
  } else {
    const future = new Date(now.getTime() + days * 24 * 60 * 60 * 1000)
    blacklistForm.bannedUntil = formatDateTime(future)
  }
}

const formatDateTime = (date) => {
  const year = date.getFullYear()
  const month = String(date.getMonth() + 1).padStart(2, '0')
  const day = String(date.getDate()).padStart(2, '0')
  const hour = String(date.getHours()).padStart(2, '0')
  const minute = String(date.getMinutes()).padStart(2, '0')
  const second = String(date.getSeconds()).padStart(2, '0')
  return `${year}-${month}-${day} ${hour}:${minute}:${second}`
}

const handleBlacklistSubmit = async () => {
  if (!blacklistForm.bannedUntil) {
    ElMessage.warning('请选择封禁截止时间')
    return
  }
  if (!blacklistForm.reason) {
    ElMessage.warning('请输入拉黑理由')
    return
  }
  try {
    await userApi.updateBlacklist(currentUser.value.id, {
      blacklisted: true,
      bannedUntil: blacklistForm.bannedUntil,
      reason: blacklistForm.reason
    })
    ElMessage.success('操作成功')
    blacklistDialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const handleUnblacklist = async (row) => {
  await ElMessageBox.confirm('确认解封该用户？', '提示', { type: 'warning' })
  try {
    await userApi.updateBlacklist(row.id, { blacklisted: false })
    ElMessage.success('解封成功')
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const openDeductDialog = (row) => {
  currentUser.value = row
  deductForm.points = 3
  deductForm.reasonType = 'NO_SHOW'
  deductForm.reasonDetail = ''
  deductDialogVisible.value = true
}

const openAddDialog = (row) => {
  currentUser.value = row
  addForm.points = 1
  addForm.reasonType = 'GOOD_CREDIT'
  addForm.reasonDetail = ''
  addDialogVisible.value = true
}

const handleDeductReasonChange = (reasonType) => {
  if (Object.prototype.hasOwnProperty.call(deductRuleMap, reasonType)) {
    deductForm.points = deductRuleMap[reasonType]
  }
}

const handleAddReasonChange = (reasonType) => {
  if (Object.prototype.hasOwnProperty.call(addRuleMap, reasonType)) {
    addForm.points = addRuleMap[reasonType]
  }
}

const handleDeductSubmit = async () => {
  if (!deductForm.reasonType) {
    ElMessage.warning('请选择扣分原因')
    return
  }
  try {
    await userApi.deductCredit(currentUser.value.id, {
      points: deductForm.points,
      reasonType: deductForm.reasonType,
      reasonDetail: deductForm.reasonDetail
    })
    ElMessage.success('扣分成功')
    deductDialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const handleAddSubmit = async () => {
  if (!addForm.reasonType) {
    ElMessage.warning('请选择加分原因')
    return
  }
  try {
    await userApi.addCredit(currentUser.value.id, {
      points: addForm.points,
      reasonType: addForm.reasonType,
      reasonDetail: addForm.reasonDetail
    })
    ElMessage.success('加分成功')
    addDialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const canEditUser = (row) => {
  if (userStore.hasRole('ADMIN')) {
    return true
  }
  const roles = row.roles || []
  return !roles.includes('ADMIN')
}

onMounted(async () => {
  await Promise.all([loadData(), loadRoleOptions()])
})
</script>

<style scoped>
.quick-time-buttons {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}
</style>
