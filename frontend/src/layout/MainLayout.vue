<template>
  <el-container class="shell" style="min-height: 100vh;">
    <el-aside width="240px" style="background:#0f172a;color:#e2e8f0;display:flex;flex-direction:column;">
      <div style="padding:20px 16px;border-bottom:1px solid #1e293b;">
        <div style="font-size:16px;font-weight:700;color:#fff;">智聘云脑 · LLM 招聘平台</div>
        <div style="margin-top:6px;font-size:12px;color:#38bdf8;">{{ portalSubtitle }}</div>
      </div>

      <el-menu
        :default-active="section?.path || ''"
        router
        background-color="#0f172a"
        text-color="#cbd5e1"
        active-text-color="#38bdf8"
        style="border-right:none;flex:1;"
      >
        <el-menu-item v-for="item in sections" :key="item.path" :index="item.path">
          {{ item.label }}
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header style="background:#fff;border-bottom:1px solid #e5e7eb;display:flex;align-items:center;justify-content:space-between;padding:0 24px;">
        <div style="font-size:17px;font-weight:600;color:#1e293b;">{{ pageTitle }}</div>
        <div style="display:flex;align-items:center;gap:12px;">
          <el-badge v-if="canChat" :value="unreadCount" :hidden="!unreadCount" :max="99">
            <el-button text type="primary" @click="router.push('/direct-chat')">站内消息</el-button>
          </el-badge>
          <el-tag :type="roleTagType" effect="dark">{{ roleLabel }}</el-tag>
          <span style="color:#475569;font-size:14px;">{{ userStore.userInfo?.realName || userStore.userInfo?.username }}</span>
          <el-button size="small" @click="handleLogout">退出登录</el-button>
        </div>
      </el-header>
      <el-main style="padding:20px;background:#f5f7fa;">
        <nav v-if="section?.tabs.length > 1" class="tabs" :aria-label="section.label">
          <router-link v-for="tab in section.tabs" :key="tab.path" :to="tab.path">{{ tab.label }}</router-link>
        </nav>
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

function group(label, ...pages) {
  const tabs = pages.map(([path, label]) => ({ path, label }))
  return { label, path: tabs[0].path, tabs }
}

const MENU_BY_ROLE = {
  JOB_SEEKER: [
    group('找工作', ['/jobs', '全部岗位']),
    group('我的简历', ['/resumes', '我的简历']),
    group('投递与面试', ['/talent', '投递与面试']),
    group('求职工具', ['/ai-chat', 'AI 求职助手'], ['/risk-community', '防骗检测与社区'])
  ],
  ENTERPRISE: [
    group('招聘概览', ['/dashboard', '招聘概览']),
    group('职位管理', ['/jobs', '职位管理']),
    group('候选人', ['/matches', '岗位匹配'], ['/resumes', '简历库'], ['/talent', '面试与人才库']),
    group('企业服务', ['/enterprise-audit', '资质认证'], ['/risk-community', '社区与申诉'])
  ],
  ADMIN: [
    group('运营分析', ['/dashboard', '运营概览'], ['/matches', '匹配质量']),
    group('审核中心', ['/enterprise-audit', '企业审核'], ['/jobs', '岗位与技能'], ['/risk-community', '风险与申诉'])
  ]
}
const canChat = computed(() => ['JOB_SEEKER', 'ENTERPRISE'].includes(role.value))
const sections = computed(() => MENU_BY_ROLE[role.value] || [])
const section = computed(() => sections.value.find(item => item.tabs.some(tab => tab.path === route.path)))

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

<style scoped>
.tabs { display:flex; flex-wrap:wrap; gap:6px; margin-bottom:16px; }
.tabs a { padding:9px 16px; font-size:14px; color:#475569; text-decoration:none; border-radius:6px; }
.tabs a:hover { background:#e2e8f0; }
.tabs .router-link-active { color:white; background:#0369a1; }
@media (max-width: 980px) {
  .shell { flex-direction:column; }
  .el-aside { width:100%; }
  .el-aside > div { display:none; }
  .el-menu { display:flex; overflow-x:auto; }
  .el-menu-item { height:44px; padding:0 14px; }
  .el-header { height:auto; min-height:46px; flex-wrap:wrap; }
  .el-main { padding:10px !important; }
}
</style>
