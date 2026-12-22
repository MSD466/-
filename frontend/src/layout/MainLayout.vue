<template>
  <el-container style="min-height: 100vh;">
    <el-aside width="240px" style="background:#0f172a;color:#e2e8f0;display:flex;flex-direction:column;">
      <div style="padding:20px 16px;border-bottom:1px solid #1e293b;">
        <div style="font-size:16px;font-weight:700;color:#fff;">智聘云脑 · LLM 招聘平台</div>
        <div style="margin-top:6px;font-size:12px;color:#38bdf8;">{{ portalSubtitle }}</div>
      </div>

      <el-menu
        :default-active="$route.path"
        router
        background-color="#0f172a"
        text-color="#cbd5e1"
        active-text-color="#38bdf8"
        style="border-right:none;flex:1;"
      >
        <el-menu-item v-for="item in roleMenus" :key="item.path" :index="item.path">
          <div style="display:flex;align-items:center;justify-content:space-between;width:100%;">
            <span>{{ item.label }}</span>
            <el-badge
              v-if="item.path === '/direct-chat' && unreadCount > 0"
              :value="unreadCount"
              :max="99"
              style="line-height:1;"
            />
          </div>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header style="background:#fff;border-bottom:1px solid #e5e7eb;display:flex;align-items:center;justify-content:space-between;padding:0 24px;">
        <div style="font-size:17px;font-weight:600;color:#1e293b;">{{ pageTitle }}</div>
        <div style="display:flex;align-items:center;gap:12px;">
          <el-tag :type="roleTagType" effect="dark">{{ roleLabel }}</el-tag>
          <span style="color:#475569;font-size:14px;">{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</span>
          <el-button size="small" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main style="padding:20px;background:#f5f7fa;">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { useUserStore } from '../stores/user'
import http from '../api/http'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const role = computed(() => userStore.role)
const unreadCount = ref(0)
let unreadTimer = null

const fetchUnreadCount = async () => {
  if (role.value !== 'JOB_SEEKER' && role.value !== 'ENTERPRISE') {
    unreadCount.value = 0
    return
  }
  try {
    const res = await http.get('/direct-chat/unread-count')
    unreadCount.value = res?.unreadCount || 0
  } catch {
    // 忽略未读数拉取异常
  }
}

const MENU_BY_ROLE = {
  JOB_SEEKER: [
    { path: '/jobs', label: '岗位浏览与一键投递' },
    { path: '/direct-chat', label: '人企直聊' },
    { path: '/resumes', label: '我的简历与校对' },
    { path: '/matches', label: '智能岗位推荐' },
    { path: '/talent', label: '我的投递与面试进度' },
    { path: '/risk-community', label: '防骗话术检测与避雷社区' },
    { path: '/ai-chat', label: 'AI 多轮求职问答助手' }
  ],
  ENTERPRISE: [
    { path: '/dashboard', label: '招聘数据与漏斗看板' },
    { path: '/direct-chat', label: '人企直聊' },
    { path: '/resumes', label: '候选人简历库' },
    { path: '/jobs', label: '职位发布管理' },
    { path: '/matches', label: '候选人智能匹配' },
    { path: '/talent', label: '面试与人才库' },
    { path: '/risk-community', label: '避雷社区与企业申诉' },
    { path: '/enterprise-audit', label: '企业资质认证' }
  ],
  ADMIN: [
    { path: '/dashboard', label: '平台运营与评测看板' },
    { path: '/enterprise-audit', label: '企业资质审核' },
    { path: '/jobs', label: '岗位风控监管与技能体系' },
    { path: '/risk-community', label: '虚假招聘复核与申诉裁决' },
    { path: '/matches', label: '人岗匹配质量与反馈监管' }
  ]
}

onMounted(() => {
  fetchUnreadCount()
  unreadTimer = setInterval(fetchUnreadCount, 8000)
})

watch(() => route.path, () => {
  fetchUnreadCount()
})

onUnmounted(() => {
  if (unreadTimer) clearInterval(unreadTimer)
})

const roleMenus = computed(() => MENU_BY_ROLE[role.value] || [])

const roleLabel = computed(() => ({
  ADMIN: '平台管理员',
  ENTERPRISE: '招聘企业 HR',
  JOB_SEEKER: '求职者'
}[role.value] || role.value))

const portalSubtitle = computed(() => ({
  ADMIN: '平台监管与治理工作台',
  ENTERPRISE: '企业智能招聘工作台',
  JOB_SEEKER: '个人智能求职工作台'
}[role.value] || ''))

const roleTagType = computed(() => ({
  ADMIN: 'danger',
  ENTERPRISE: 'primary',
  JOB_SEEKER: 'success'
}[role.value] || 'info'))

const pageTitle = computed(() => {
  const map = route.meta?.titleByRole
  return (map && map[role.value]) || route.meta?.title || ''
})

const handleLogout = () => {
  userStore.logout()
  router.push('/login')
}
</script>
