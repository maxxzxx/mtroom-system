<template>
  <div class="login-container">
    <el-card class="login-card">
      <h2 style="text-align: center; margin-bottom: 30px;">校园会议室预约系统</h2>
      <el-tabs v-model="activeTab">
        <el-tab-pane label="登录" name="login">
          <el-form :model="loginForm" :rules="loginRules" ref="loginFormRef" @submit.prevent>
            <el-form-item prop="username">
              <el-input v-model="loginForm.username" placeholder="用户名" prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="loginForm.password" type="password" placeholder="密码" 
                        prefix-icon="Lock" show-password @keyup.enter="handleLogin" />
            </el-form-item>
            <el-form-item>
              <el-button type="primary" native-type="button" style="width: 100%;" :loading="loading" @click="handleLogin">
                登录
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
        <el-tab-pane label="注册" name="register">
          <el-form :model="registerForm" :rules="registerRules" ref="registerFormRef" @submit.prevent>
            <el-form-item prop="username">
              <el-input v-model="registerForm.username" placeholder="用户名" prefix-icon="User" />
            </el-form-item>
            <el-form-item prop="password">
              <el-input v-model="registerForm.password" type="password" placeholder="密码" 
                        prefix-icon="Lock" show-password />
            </el-form-item>
            <el-form-item prop="realName">
              <el-input v-model="registerForm.realName" placeholder="真实姓名" prefix-icon="Avatar" />
            </el-form-item>
            <el-form-item prop="phone">
              <el-input v-model="registerForm.phone" placeholder="手机号" prefix-icon="Phone" />
            </el-form-item>
            <el-form-item prop="email">
              <el-input v-model="registerForm.email" placeholder="邮箱（可选）" prefix-icon="Message" />
            </el-form-item>
            <el-form-item prop="userType">
              <el-select v-model="registerForm.userType" placeholder="用户类型" style="width: 100%;">
                <el-option label="学生" value="STUDENT" />
                <el-option label="教师" value="TEACHER" />
                <el-option label="职工" value="STAFF" />
              </el-select>
            </el-form-item>
            <el-form-item>
              <el-button type="primary" native-type="button" style="width: 100%;" :loading="loading" @click="handleRegister">
                注册
              </el-button>
            </el-form-item>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { authApi } from '@/api'
import { useUserStore } from '@/stores/user'

const router = useRouter()
const userStore = useUserStore()

const activeTab = ref('login')
const loading = ref(false)

const loginForm = ref({ username: '', password: '' })
const loginFormRef = ref()
const loginRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

const registerForm = ref({
  username: '',
  password: '',
  realName: '',
  phone: '',
  email: '',
  userType: 'STUDENT'
})
const registerFormRef = ref()
const registerRules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }],
  realName: [{ required: true, message: '请输入真实姓名', trigger: 'blur' }],
  phone: [{ required: true, message: '请输入手机号', trigger: 'blur' }],
  userType: [{ required: true, message: '请选择用户类型', trigger: 'change' }]
}

const handleLogin = async () => {
  await loginFormRef.value.validate()
  loading.value = true
  try {
    const res = await authApi.login(loginForm.value)
    userStore.setToken(res.accessToken)
    userStore.setUserInfo(res.userInfo)
    ElMessage.success('登录成功')
    router.push('/')
  } catch (error) {
    if (error.message && error.message.startsWith('{')) {
      // 处理拉黑错误
      try {
        const banInfo = JSON.parse(error.message)
        if (banInfo.bannedUntil && banInfo.reason) {
          await ElMessageBox.alert(
            `<div style="text-align: left;">
              <p><strong>封禁截止时间：</strong>${banInfo.bannedUntil}</p>
              <p><strong>拉黑理由：</strong>${banInfo.reason}</p>
              <p style="margin-top: 10px; color: #909399;">如有疑问，请联系管理员</p>
            </div>`,
            '账号已被拉黑',
            {
              dangerouslyUseHTMLString: true,
              type: 'warning'
            }
          )
          return
        }
      } catch (e) {
        // JSON 解析失败，继续正常错误处理
      }
    }
    console.error(error)
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  await registerFormRef.value.validate()
  loading.value = true
  try {
    await authApi.register(registerForm.value)
    ElMessage.success('注册成功，请登录')
    activeTab.value = 'login'
  } catch (error) {
    console.error(error)
  } finally {
    loading.value = false
  }
}
</script>

<style scoped>
.login-container {
  display: flex;
  justify-content: center;
  align-items: center;
  min-height: 100vh;
  background: linear-gradient(135deg, #f4f8ff 0%, #dbeafe 55%, #bfdbfe 100%);
}

.login-card {
  width: 400px;
  padding: 20px;
  border-radius: 18px;
  border: 1px solid rgba(59, 130, 246, 0.12);
  box-shadow: 0 18px 45px rgba(37, 99, 235, 0.12);
  backdrop-filter: blur(6px);
}

.login-card :deep(.el-card__body) {
  padding: 28px 28px 18px;
}

.login-card :deep(.el-tabs__item.is-active) {
  color: #2563eb;
}

.login-card :deep(.el-tabs__active-bar) {
  background-color: #2563eb;
}

.login-card :deep(.el-button--primary) {
  background: linear-gradient(135deg, #2563eb 0%, #1d4ed8 100%);
  border-color: #2563eb;
}

.login-card :deep(.el-button--primary:hover) {
  background: linear-gradient(135deg, #3b82f6 0%, #2563eb 100%);
  border-color: #3b82f6;
}

</style>
