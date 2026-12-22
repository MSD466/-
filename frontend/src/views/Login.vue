<template>
  <div style="min-height:100vh;display:flex;align-items:center;justify-content:center;background:linear-gradient(135deg,#0f172a 0%,#1e3a8a 100%);">
    <el-card style="width:440px;border-radius:12px;">
      <template #header>
        <div style="text-align:center;">
          <h2 style="margin:0 0 6px;color:#0f172a;">基于大模型的简历解析与岗位匹配系统</h2>
          <p style="margin:0;color:#64748b;font-size:13px;">Spring Boot + DeepSeek LLM + MyBatis + Vue 3</p>
        </div>
      </template>

      <el-tabs v-model="activeTab" stretch>
        <el-tab-pane label="账号登录" name="login">
          <el-form :model="loginForm" label-position="top">
            <el-form-item label="手机号 / 用户名">
              <el-input v-model="loginForm.username" placeholder="请输入手机号或用户名" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="loginForm.password" type="password" show-password placeholder="请输入密码" @keyup.enter="handleLogin" />
            </el-form-item>
            <el-button type="primary" style="width:100%;" :loading="loading" @click="handleLogin">登 录</el-button>
          </el-form>

          <el-divider>演示账号一键填充（密码均为 123456）</el-divider>
          <div style="display:flex;gap:8px;justify-content:space-between;">
            <el-button size="small" @click="fillDemo('admin')">管理员 (admin)</el-button>
            <el-button size="small" @click="fillDemo('hr_guilin')">企业HR (hr_guilin)</el-button>
            <el-button size="small" @click="fillDemo('seeker_mo')">求职者 (seeker_mo)</el-button>
          </div>
        </el-tab-pane>

        <el-tab-pane label="手机号注册" name="register">
          <el-form :model="regForm" label-position="top">
            <el-form-item label="角色类型">
              <el-radio-group v-model="regForm.role">
                <el-radio value="JOB_SEEKER">求职者</el-radio>
                <el-radio value="ENTERPRISE">招聘企业</el-radio>
              </el-radio-group>
            </el-form-item>
            <el-form-item label="手机号">
              <el-input
                v-model="regForm.phone"
                maxlength="11"
                placeholder="请输入11位手机号"
                clearable
              />
            </el-form-item>
            <el-form-item label="短信验证码">
              <div style="display:flex;gap:8px;width:100%;">
                <el-input
                  v-model="regForm.smsCode"
                  maxlength="6"
                  placeholder="请输入6位验证码"
                  style="flex:1;"
                />
                <el-button
                  type="primary"
                  plain
                  :disabled="countdown > 0 || sendingCode"
                  :loading="sendingCode"
                  style="width:128px;"
                  @click="handleSendCode"
                >
                  {{ countdown > 0 ? `${countdown}s 后重发` : '获取验证码' }}
                </el-button>
              </div>
              <div v-if="mockCodeHint" style="margin-top:4px;font-size:12px;color:#0284c7;">
                {{ mockCodeHint }}
              </div>
            </el-form-item>
            <el-form-item label="设置密码">
              <el-input v-model="regForm.password" type="password" show-password placeholder="请设置不少于6位的登录密码" @keyup.enter="handleRegister" />
            </el-form-item>
            <el-button type="success" style="width:100%;" :loading="loading" @click="handleRegister">验证并注册登录</el-button>
          </el-form>
        </el-tab-pane>
      </el-tabs>
    </el-card>
  </div>
</template>

<script setup>
import { onUnmounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'
import { getHomePathByRole } from '../router'

const PHONE_REG = /^1[3-9]\d{9}$/

const router = useRouter()
const userStore = useUserStore()
const activeTab = ref('login')
const loading = ref(false)
const sendingCode = ref(false)
const countdown = ref(0)
const mockCodeHint = ref('')
let countdownTimer = null

const loginForm = ref({ username: 'hr_guilin', password: '123456' })
const regForm = ref({ phone: '', smsCode: '', password: '', role: 'JOB_SEEKER' })

const fillDemo = (u) => {
  loginForm.value.username = u
  loginForm.value.password = '123456'
}

const startCountdown = () => {
  countdown.value = 60
  if (countdownTimer) clearInterval(countdownTimer)
  countdownTimer = setInterval(() => {
    countdown.value -= 1
    if (countdown.value <= 0) {
      clearInterval(countdownTimer)
      countdownTimer = null
    }
  }, 1000)
}

const handleSendCode = async () => {
  const phone = regForm.value.phone.trim()
  if (!PHONE_REG.test(phone)) {
    ElMessage.warning('请输入正确的11位手机号')
    return
  }
  sendingCode.value = true
  try {
    const res = await http.post('/auth/send-code', { phone })
    startCountdown()
    if (res?.mockCode) {
      mockCodeHint.value = `【演示短信】验证码：${res.mockCode}（5分钟内有效）`
      ElMessage.success(`验证码已发送（演示验证码：${res.mockCode}）`)
    } else {
      ElMessage.success('短信验证码已发送，请注意查收')
    }
  } finally {
    sendingCode.value = false
  }
}

const handleLogin = async () => {
  loading.value = true
  try {
    const info = await userStore.login(loginForm.value.username, loginForm.value.password)
    ElMessage.success('登录成功')
    router.push(getHomePathByRole(info.role))
  } finally {
    loading.value = false
  }
}

const handleRegister = async () => {
  const phone = regForm.value.phone.trim()
  if (!PHONE_REG.test(phone)) {
    ElMessage.warning('请输入正确的11位手机号')
    return
  }
  if (!/^\d{6}$/.test(regForm.value.smsCode.trim())) {
    ElMessage.warning('请输入6位短信验证码')
    return
  }
  if (!regForm.value.password || regForm.value.password.length < 6) {
    ElMessage.warning('密码长度不能少于6位')
    return
  }

  loading.value = true
  try {
    const info = await userStore.register({
      phone,
      smsCode: regForm.value.smsCode.trim(),
      password: regForm.value.password,
      role: regForm.value.role
    })
    ElMessage.success('手机号验证成功，欢迎加入！')
    router.push(getHomePathByRole(info.role))
  } finally {
    loading.value = false
  }
}

onUnmounted(() => {
  if (countdownTimer) clearInterval(countdownTimer)
})
</script>
