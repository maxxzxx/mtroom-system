<template>
  <div class="room-list">
    <el-card>
      <template #header>
        <div class="card-header">
          <h3>会议室管理</h3>
          <el-button v-if="userStore.hasRole('ADMIN')" type="primary" @click="handleCreate">
            <el-icon><Plus /></el-icon>
            新增会议室
          </el-button>
        </div>
      </template>
      
      <el-form :inline="true">
        <el-form-item label="关键字">
          <el-input v-model="queryForm.keyword" placeholder="编号/名称" clearable />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="queryForm.status" placeholder="全部" clearable style="width: 160px;">
            <el-option label="可用" value="AVAILABLE" />
            <el-option label="维护中" value="MAINTENANCE" />
            <el-option label="停用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="loadData">查询</el-button>
        </el-form-item>
      </el-form>

      <el-table :data="tableData" stripe>
        <el-table-column prop="roomCode" label="会议室编号" />
        <el-table-column prop="roomName" label="会议室名称" />
        <el-table-column prop="building" label="楼栋" />
        <el-table-column prop="roomNo" label="房间号" />
        <el-table-column prop="capacity" label="容纳人数" />
        <el-table-column prop="status" label="状态">
          <template #default="{ row }">
            <el-tag :type="row.status === 'AVAILABLE' ? 'success' : 'danger'">
              {{ statusMap[row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" :width="userStore.hasRole('ADMIN') ? 330 : 180">
          <template #default="{ row }">
            <el-button link type="info" @click="handleDetail(row)">详情</el-button>
            <el-button link type="warning" @click="openRepairDialog(row)">报修</el-button>
            <template v-if="userStore.hasRole('ADMIN')">
            <el-button link type="primary" @click="handleEdit(row)">编辑</el-button>
            <el-button link type="warning" @click="handleChangeStatus(row)">修改状态</el-button>
            <el-button link type="danger" @click="handleDelete(row)">删除</el-button>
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

    <el-dialog v-model="dialogVisible" :title="dialogTitle" width="500px">
      <el-form :model="form" :rules="rules" ref="formRef" label-width="100px">
        <el-form-item label="会议室编号" prop="roomCode">
          <el-input v-model="form.roomCode" />
        </el-form-item>
        <el-form-item label="会议室名称" prop="roomName">
          <el-input v-model="form.roomName" />
        </el-form-item>
        <el-form-item label="楼栋" prop="building">
          <el-input v-model="form.building" />
        </el-form-item>
        <el-form-item label="房间号" prop="roomNo">
          <el-input v-model="form.roomNo" />
        </el-form-item>
        <el-form-item label="容纳人数" prop="capacity">
          <el-input-number v-model="form.capacity" :min="1" />
        </el-form-item>
        <el-form-item label="会议室图片">
          <el-upload
            class="room-upload"
            :show-file-list="false"
            :http-request="handleRoomImageUpload"
            accept="image/png,image/jpeg,image/jpg,image/webp,image/gif"
          >
            <el-button :loading="uploading" type="primary" plain>上传图片</el-button>
          </el-upload>
          <div v-if="form.imageUrl" class="room-image-preview-wrap">
            <el-image :src="form.imageUrl" class="room-image-preview" fit="cover" :preview-src-list="[form.imageUrl]" preview-teleported />
            <el-button link type="danger" @click="form.imageUrl = ''">移除</el-button>
          </div>
        </el-form-item>
        <el-form-item label="状态" prop="status">
          <el-select v-model="form.status" style="width: 100%;">
            <el-option label="可用" value="AVAILABLE" />
            <el-option label="维护中" value="MAINTENANCE" />
            <el-option label="停用" value="DISABLED" />
          </el-select>
        </el-form-item>
        <el-form-item label="备注">
          <el-input type="textarea" v-model="form.remark" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="statusDialogVisible" title="修改状态" width="400px">
      <el-form label-width="80px">
        <el-form-item label="新状态">
          <el-select v-model="newStatus" placeholder="请选择状态" style="width: 100%;">
            <el-option label="可用" value="AVAILABLE" />
            <el-option label="维护中" value="MAINTENANCE" />
            <el-option label="停用" value="DISABLED" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="statusDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleStatusSubmit">确定</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="会议室详情" width="640px">
      <el-descriptions :column="2" border>
        <el-descriptions-item label="会议室编号">{{ detailRoom?.roomCode || '-' }}</el-descriptions-item>
        <el-descriptions-item label="会议室名称">{{ detailRoom?.roomName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="楼栋">{{ detailRoom?.building || '-' }}</el-descriptions-item>
        <el-descriptions-item label="房间号">{{ detailRoom?.roomNo || '-' }}</el-descriptions-item>
        <el-descriptions-item label="容纳人数">{{ detailRoom?.capacity || '-' }}</el-descriptions-item>
        <el-descriptions-item label="状态">{{ statusMap[detailRoom?.status] || '-' }}</el-descriptions-item>
        <el-descriptions-item label="备注" :span="2">{{ detailRoom?.remark || '-' }}</el-descriptions-item>
        <el-descriptions-item label="会议室图片" :span="2">
          <el-image
            v-if="detailRoom?.imageUrl"
            :src="detailRoom.imageUrl"
            style="width: 320px; height: 200px; border-radius: 6px;"
            fit="cover"
            :preview-src-list="[detailRoom.imageUrl]"
            preview-teleported
          />
          <span v-else style="color: #909399;">暂无图片</span>
        </el-descriptions-item>
      </el-descriptions>
      <template #footer>
        <el-button type="primary" @click="detailVisible = false">关闭</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="repairDialogVisible" title="提交报修" width="520px">
      <el-form :model="repairForm" label-width="90px">
        <el-form-item label="会议室">
          <el-input :model-value="currentRoom?.roomName ? `${currentRoom.roomName} (${currentRoom.building}-${currentRoom.roomNo})` : ''" disabled />
        </el-form-item>
        <el-form-item label="问题类型">
          <el-select v-model="repairForm.issueType" placeholder="请选择" style="width: 100%;">
            <el-option label="设备故障" value="设备故障" />
            <el-option label="投影/屏幕异常" value="投影/屏幕异常" />
            <el-option label="空调照明异常" value="空调照明异常" />
            <el-option label="桌椅门窗损坏" value="桌椅门窗损坏" />
            <el-option label="卫生环境问题" value="卫生环境问题" />
            <el-option label="其他" value="其他" />
          </el-select>
        </el-form-item>
        <el-form-item label="报修说明">
          <el-input type="textarea" v-model="repairForm.description" :rows="4" maxlength="300" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="repairDialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleRepairSubmit">提交报修</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { roomApi, roomRepairApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()

const queryForm = reactive({
  pageNum: 1,
  pageSize: 10,
  keyword: '',
  status: ''
})

const tableData = ref([])
const total = ref(0)

const statusMap = {
  AVAILABLE: '可用',
  MAINTENANCE: '维护中',
  DISABLED: '停用',
  PAUSED: '暂停'
}

const dialogVisible = ref(false)
const dialogTitle = ref('')
const form = ref({})
const formRef = ref()
const detailVisible = ref(false)
const detailRoom = ref(null)
const uploading = ref(false)
const statusDialogVisible = ref(false)
const newStatus = ref('')
const currentRoom = ref(null)
const repairDialogVisible = ref(false)
const repairForm = reactive({
  issueType: '',
  description: ''
})

const rules = {
  roomCode: [{ required: true, message: '请输入会议室编号', trigger: 'blur' }],
  roomName: [{ required: true, message: '请输入会议室名称', trigger: 'blur' }],
  building: [{ required: true, message: '请输入楼栋', trigger: 'blur' }],
  roomNo: [{ required: true, message: '请输入房间号', trigger: 'blur' }],
  capacity: [{ required: true, message: '请输入容纳人数', trigger: 'blur' }]
}

const loadData = async () => {
  try {
    const res = await roomApi.list(queryForm)
    tableData.value = res.records || []
    total.value = res.total || 0
  } catch (error) {
    console.error(error)
  }
}

const handleCreate = () => {
  form.value = { status: 'AVAILABLE', imageUrl: '' }
  dialogTitle.value = '新增会议室'
  dialogVisible.value = true
}

const handleEdit = (row) => {
  form.value = { ...row }
  dialogTitle.value = '编辑会议室'
  dialogVisible.value = true
}

const handleDetail = (row) => {
  detailRoom.value = { ...row }
  detailVisible.value = true
}

const handleRoomImageUpload = async ({ file, onSuccess, onError }) => {
  uploading.value = true
  try {
    const res = await roomApi.uploadImage(file)
    form.value.imageUrl = res.url
    if (onSuccess) onSuccess(res)
    ElMessage.success('图片上传成功')
  } catch (error) {
    if (onError) onError(error)
    console.error(error)
  } finally {
    uploading.value = false
  }
}

const handleSubmit = async () => {
  await formRef.value.validate()
  try {
    if (form.value.id) {
      await roomApi.update(form.value.id, form.value)
      ElMessage.success('更新成功')
    } else {
      await roomApi.create(form.value)
      ElMessage.success('创建成功')
    }
    dialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const handleChangeStatus = (row) => {
  currentRoom.value = row
  newStatus.value = row.status
  statusDialogVisible.value = true
}

const handleStatusSubmit = async () => {
  if (!newStatus.value) {
    ElMessage.warning('请选择状态')
    return
  }
  try {
    await roomApi.updateStatus(currentRoom.value.id, newStatus.value)
    ElMessage.success('状态修改成功')
    statusDialogVisible.value = false
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const handleDelete = async (row) => {
  await ElMessageBox.confirm('确定删除该会议室吗？', '提示', { type: 'warning' })
  try {
    await roomApi.delete(row.id)
    ElMessage.success('删除成功')
    loadData()
  } catch (error) {
    console.error(error)
  }
}

const openRepairDialog = (row) => {
  currentRoom.value = row
  repairForm.issueType = ''
  repairForm.description = ''
  repairDialogVisible.value = true
}

const handleRepairSubmit = async () => {
  if (!repairForm.issueType) {
    ElMessage.warning('请选择问题类型')
    return
  }
  if (!repairForm.description) {
    ElMessage.warning('请输入报修说明')
    return
  }
  try {
    await roomRepairApi.create({
      roomId: currentRoom.value.id,
      issueType: repairForm.issueType,
      description: repairForm.description
    })
    ElMessage.success('报修已提交')
    repairDialogVisible.value = false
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

.room-image-preview-wrap {
  margin-top: 8px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.room-image-preview {
  width: 88px;
  height: 56px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}
</style>
