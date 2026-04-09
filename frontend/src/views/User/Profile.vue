<template>
  <div class="profile-page">
    <el-card>
      <template #header>
        <h3>个人档案</h3>
      </template>

      <el-form :model="form" :rules="rules" ref="formRef" label-width="110px" style="max-width: 560px;">
        <el-form-item label="用户名">
          <el-input v-model="form.username" disabled />
        </el-form-item>
        <el-form-item label="真实姓名" prop="realName">
          <el-input v-model="form.realName" />
        </el-form-item>
        <el-form-item label="手机号" prop="phone">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="邮箱" prop="email">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="用户类型">
          <el-input v-model="form.userType" disabled />
        </el-form-item>
        <el-form-item label="账号状态">
          <el-input v-model="form.status" disabled />
        </el-form-item>
        <el-form-item label="信用分">
          <div>
            <span class="credit-score">{{ form.creditScore }}</span>
            <div class="credit-tip">{{ creditRuleTip }}</div>
          </div>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="loading" @click="handleSubmit">保存修改</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card style="margin-top: 16px;">
      <template #header>
        <h3>修改密码</h3>
      </template>

      <el-form :model="passwordForm" :rules="passwordRules" ref="passwordFormRef" label-width="110px" style="max-width: 560px;">
        <el-form-item label="原密码" prop="oldPassword">
          <el-input v-model="passwordForm.oldPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="新密码" prop="newPassword">
          <el-input v-model="passwordForm.newPassword" type="password" show-password />
        </el-form-item>
        <el-form-item label="确认新密码" prop="confirmPassword">
          <el-input v-model="passwordForm.confirmPassword" type="password" show-password />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="passwordLoading" @click="handlePasswordSubmit">修改密码</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { userApi } from '@/api'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const formRef = ref()
const passwordFormRef = ref()
const loading = ref(false)
const passwordLoading = ref(false)

const statusMap = {
  ACTIVE: '正常',
  DISABLED: '禁用',
  BLACKLISTED: '已拉黑'
}

const userTypeMap = {
  STUDENT: '学生',
  TEACHER: '教师',
  STAFF: '职工',
  ADMIN: '管理员'
}

const form = reactive({
  username: '',
  realName: '',
  phone: '',
  email: '',
  userType: '',
  status: '',
  creditScore: ''
})
const creditRuleTip = ref('信用分低于5分时，系统每周自动恢复1分，直至恢复到5分；信用分为0时不可预约。')

const rules = {
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }]
}

const passwordForm = reactive({
  oldPassword: '',
  newPassword: '',
  confirmPassword: ''
})

const validateConfirmPassword = (rule, value, callback) => {
  if (!value) {
    callback(new Error('请再次输入新密码'))
  } else if (value !== passwordForm.newPassword) {
    callback(new Error('两次输入的新密码不一致'))
  } else {
    callback()
  }
}

const passwordRules = {
  oldPassword: [{ required: true, message: '请输入原密码', trigger: 'blur' }],
  newPassword: [
    { required: true, message: '请输入新密码', trigger: 'blur' },
    { min: 6, message: '新密码至少6位', trigger: 'blur' }
  ],
  confirmPassword: [{ validator: validateConfirmPassword, trigger: 'blur' }]
}

const loadProfile = async () => {
  try {
    const profile = await userApi.myProfile()
    form.username = profile.username || ''
    form.realName = profile.realName || ''
    form.phone = profile.phone || ''
    form.email = profile.email || ''
    form.userType = userTypeMap[profile.userType] || profile.userType || ''
    form.status = statusMap[profile.status] || profile.status || ''
    form.creditScore = profile.creditScore ?? ''
    creditRuleTip.value = profile.creditRuleTip || creditRuleTip.value
  } catch (error) {
    console.error(error)
  }
}

const handleSubmit = async () => {
  await formRef.value.validate()
  loading.value = true
  try {
    await userApi.updateMyProfile({
      realName: form.realName,
      phone: form.phone,
      email: form.email
    })
    userStore.setUserInfo({ ...(userStore.userInfo || {}), realName: form.realName })
    ElMessage.success('个人档案已更新')
    loadProfile()
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handlePasswordSubmit = async () => {
  await passwordFormRef.value.validate()
  passwordLoading.value = true
  try {
    await userApi.updateMyPassword({
      oldPassword: passwordForm.oldPassword,
      newPassword: passwordForm.newPassword
    })
    ElMessage.success('密码修改成功，请重新登录')
    userStore.logout()
    location.href = '/login'
  } catch (error) {
    console.error(error)
  } finally {
    passwordLoading.value = false
  }
}

onMounted(() => {
  loadProfile()
})
</script>

<style scoped>
.profile-page {
  width: 100%;
  max-width: 650px;
  margin: 0 auto;
}

.credit-score {
  font-size: 18px;
  font-weight: 700;
  color: #7c7c7c;
}

.credit-tip {
  margin-top: 6px;
  color: #909399;
  font-size: 13px;
  line-height: 1.6;
  max-width: 420px;
}
</style>
