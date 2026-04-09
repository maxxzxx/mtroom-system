<template>
  <div class="role-permission-page">
    <el-card>
      <template #header>
        <h3>角色权限管理</h3>
      </template>

      <div class="toolbar">
        <el-form inline>
          <el-form-item label="角色">
            <el-select v-model="selectedRoleId" placeholder="请选择角色" style="width: 280px" @change="loadDetail">
              <el-option
                v-for="role in roles"
                :key="role.id"
                :label="`${role.roleName} (${role.roleCode})`"
                :value="role.id"
              />
            </el-select>
          </el-form-item>
          <el-form-item>
            <el-button type="primary" @click="openCreateDialog">新建角色</el-button>
            <el-button type="danger" :disabled="!selectedRoleId || isAdminRole" @click="handleDeleteRole">删除角色</el-button>
          </el-form-item>
        </el-form>
      </div>

      <el-empty v-if="!selectedRoleId" description="请选择角色后配置权限" />

      <template v-else>
        <el-alert
          :title="`当前角色：${selectedRoleName}`"
          type="info"
          :closable="false"
          style="margin-bottom: 16px"
        />

        <el-alert
          v-if="isAdminRole"
          title="管理员角色权限不可更改、不可删除"
          type="warning"
          :closable="false"
          style="margin-bottom: 16px"
        />

        <el-checkbox-group v-model="checkedPermissions" class="permission-group">
          <el-card
            v-for="category in categoryList"
            :key="category"
            class="category-card"
            shadow="never"
          >
            <div class="category-header">
              <span class="category-title">{{ getCategoryTitle(category) }}</span>
              <el-button link type="primary" :disabled="isAdminRole" @click="toggleCategory(category)">
                {{ isCategoryAllChecked(category) ? '全不选' : '全选' }}
              </el-button>
            </div>
            <div class="category-content">
              <el-checkbox
                v-for="perm in groupedPermissions[category]"
                :key="perm.permissionCode"
                :label="perm.permissionCode"
                :disabled="isAdminRole"
              >
                {{ perm.permissionName }}
                <span class="perm-code">({{ perm.permissionCode }})</span>
              </el-checkbox>
            </div>
          </el-card>
        </el-checkbox-group>

        <div class="actions">
          <el-button :loading="saving" :disabled="isAdminRole" @click="resetSelection">重置</el-button>
          <el-button type="primary" :loading="saving" :disabled="isAdminRole" @click="savePermissions">保存权限</el-button>
        </div>
      </template>

      <el-dialog v-model="createDialogVisible" title="新建角色" width="520px">
        <el-form :model="createForm" label-width="100px">
          <el-form-item label="角色编码">
            <el-input v-model="createForm.roleCode" placeholder="如：AUDITOR（自动转大写）" maxlength="50" />
          </el-form-item>
          <el-form-item label="角色名称">
            <el-input v-model="createForm.roleName" placeholder="请输入角色名称" maxlength="50" />
          </el-form-item>
          <el-form-item label="角色说明">
            <el-input v-model="createForm.description" type="textarea" :rows="3" maxlength="255" show-word-limit />
          </el-form-item>
        </el-form>
        <template #footer>
          <el-button @click="createDialogVisible = false">取消</el-button>
          <el-button type="primary" :loading="creating" @click="handleCreateRole">确定</el-button>
        </template>
      </el-dialog>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { rolePermissionApi, userApi } from '@/api'

const roles = ref([])
const permissions = ref([])
const selectedRoleId = ref(null)
const selectedRoleName = ref('')
const checkedPermissions = ref([])
const originPermissions = ref([])
const saving = ref(false)
const createDialogVisible = ref(false)
const creating = ref(false)
const createForm = ref({
  roleCode: '',
  roleName: '',
  description: ''
})

const currentRole = computed(() => roles.value.find(item => item.id === selectedRoleId.value) || null)
const isAdminRole = computed(() => currentRole.value?.roleCode === 'ADMIN')

const groupedPermissions = computed(() => {
  const groups = {}
  for (const item of permissions.value) {
    const category = item.category || '未分类'
    if (!groups[category]) {
      groups[category] = []
    }
    groups[category].push(item)
  }
  Object.keys(groups).forEach(key => {
    groups[key].sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
  })
  return groups
})

const categoryList = computed(() => Object.keys(groupedPermissions.value))

const getCategoryTitle = (category) => {
  const map = {
    通用: '通用权限',
    会议室: '会议室权限',
    预约: '预约权限',
    审批: '审批权限',
    报修: '报修权限',
    论坛: '论坛权限',
    公告: '公告权限',
    统计: '统计权限',
    系统管理: '系统管理权限',
    未分类: '未分类权限'
  }
  return map[category] || `${category}权限`
}

const fetchMeta = async () => {
  const res = await rolePermissionApi.meta()
  roles.value = res.roles || []
  permissions.value = res.permissions || []
  if (!selectedRoleId.value && roles.value.length > 0) {
    selectedRoleId.value = roles.value[0].id
    await loadDetail()
  }
}

const loadDetail = async () => {
  if (!selectedRoleId.value) return
  const role = roles.value.find(item => item.id === selectedRoleId.value)
  selectedRoleName.value = role ? `${role.roleName} (${role.roleCode})` : ''
  const res = await rolePermissionApi.detail(selectedRoleId.value)
  originPermissions.value = Array.isArray(res.permissionCodes) ? [...res.permissionCodes] : []
  checkedPermissions.value = Array.isArray(res.permissionCodes) ? [...res.permissionCodes] : []
}

const resetSelection = () => {
  checkedPermissions.value = [...originPermissions.value]
}

const isCategoryAllChecked = (category) => {
  const items = groupedPermissions.value[category] || []
  if (items.length === 0) return false
  return items.every(item => checkedPermissions.value.includes(item.permissionCode))
}

const toggleCategory = (category) => {
  const items = groupedPermissions.value[category] || []
  const codes = items.map(item => item.permissionCode)
  const current = new Set(checkedPermissions.value)

  if (isCategoryAllChecked(category)) {
    codes.forEach(code => current.delete(code))
  } else {
    codes.forEach(code => current.add(code))
  }
  checkedPermissions.value = Array.from(current)
}

const savePermissions = async () => {
  if (!selectedRoleId.value || isAdminRole.value) return
  saving.value = true
  try {
    await rolePermissionApi.update(selectedRoleId.value, checkedPermissions.value)
    originPermissions.value = [...checkedPermissions.value]
    ElMessage.success('权限保存成功')
  } catch (error) {
    console.error(error)
  } finally {
    saving.value = false
  }
}

const openCreateDialog = () => {
  createForm.value = {
    roleCode: '',
    roleName: '',
    description: ''
  }
  createDialogVisible.value = true
}

const handleCreateRole = async () => {
  const roleCode = (createForm.value.roleCode || '').trim().toUpperCase()
  const roleName = (createForm.value.roleName || '').trim()
  const description = (createForm.value.description || '').trim()
  if (!roleCode || !roleName) {
    ElMessage.warning('请填写角色编码与角色名称')
    return
  }
  creating.value = true
  try {
    const res = await userApi.createRole({ roleCode, roleName, description })
    createDialogVisible.value = false
    ElMessage.success('角色创建成功')
    await fetchMeta()
    if (res?.id) {
      selectedRoleId.value = res.id
      await loadDetail()
    }
  } catch (error) {
    console.error(error)
  } finally {
    creating.value = false
  }
}

const handleDeleteRole = async () => {
  if (!selectedRoleId.value || isAdminRole.value) return
  try {
    let transferToUser = false
    try {
      await ElMessageBox.confirm(
        '该操作会删除角色。确定：先将该角色下用户迁移到 USER 再删除；取消：直接删除（仅当角色下无用户时成功）。',
        '删除角色',
        {
          type: 'warning',
          confirmButtonText: '迁移并删除',
          cancelButtonText: '直接删除',
          distinguishCancelAndClose: true
        }
      )
      transferToUser = true
    } catch (action) {
      if (action === 'cancel') {
        transferToUser = false
      } else {
        return
      }
    }

    const deletedId = selectedRoleId.value
    await userApi.deleteRole(deletedId, transferToUser)
    ElMessage.success('角色删除成功')
    await fetchMeta()
    if (selectedRoleId.value === deletedId) {
      const firstRole = roles.value[0]
      selectedRoleId.value = firstRole ? firstRole.id : null
      if (selectedRoleId.value) {
        await loadDetail()
      }
    }
  } catch (error) {
    console.error(error)
  }
}

onMounted(async () => {
  try {
    await fetchMeta()
  } catch (error) {
    console.error(error)
  }
})
</script>

<style scoped>
.role-permission-page {
  max-width: 1200px;
  margin: 0 auto;
}

.toolbar {
  margin-bottom: 12px;
}

.permission-group {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12px;
}

.category-card {
  border-radius: 10px;
}

.category-card :deep(.el-card__body) {
  padding-top: 12px;
}

.category-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 10px;
  padding-bottom: 8px;
  border-bottom: 1px solid #ebeef5;
}

.category-title {
  font-weight: 600;
}

.category-content {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.perm-code {
  color: #909399;
  margin-left: 4px;
  font-size: 12px;
}

.actions {
  margin-top: 18px;
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 960px) {
  .permission-group {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 640px) {
  .permission-group {
    grid-template-columns: 1fr;
  }
}
</style>
