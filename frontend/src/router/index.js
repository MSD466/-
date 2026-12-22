import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import MainLayout from '../layout/MainLayout.vue'

export function getHomePathByRole(role) {
  if (role === 'JOB_SEEKER') return '/jobs'
  return '/dashboard'
}

const routes = [
  { path: '/login', name: 'Login', component: () => import('../views/Login.vue') },
  {
    path: '/',
    component: MainLayout,
    redirect: () => {
      const userInfo = JSON.parse(localStorage.getItem('userInfo') || 'null')
      return getHomePathByRole(userInfo?.role)
    },
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../views/Dashboard.vue'),
        meta: {
          roles: ['ENTERPRISE', 'ADMIN'],
          titleByRole: { ENTERPRISE: '招聘数据与漏斗看板', ADMIN: '平台运营与评测看板' }
        }
      },
      {
        path: 'resumes',
        name: 'Resumes',
        component: () => import('../views/ResumeUploadProofread.vue'),
        meta: {
          roles: ['JOB_SEEKER', 'ENTERPRISE'],
          titleByRole: { JOB_SEEKER: '我的简历与校对', ENTERPRISE: '候选人简历库' }
        }
      },
      {
        path: 'jobs',
        name: 'Jobs',
        component: () => import('../views/JobList.vue'),
        meta: {
          roles: ['JOB_SEEKER', 'ENTERPRISE', 'ADMIN'],
          titleByRole: {
            JOB_SEEKER: '找工作',
            ENTERPRISE: '职位发布管理',
            ADMIN: '岗位风控监管与技能标签体系'
          }
        }
      },
      {
        path: 'matches',
        name: 'Matches',
        component: () => import('../views/MatchCenter.vue'),
        meta: {
          roles: ['JOB_SEEKER', 'ENTERPRISE', 'ADMIN'],
          titleByRole: {
            JOB_SEEKER: '智能岗位推荐',
            ENTERPRISE: '候选人智能匹配',
            ADMIN: '人岗匹配质量与反馈监管'
          }
        }
      },
      {
        path: 'talent',
        name: 'Talent',
        component: () => import('../views/TalentPool.vue'),
        meta: {
          roles: ['JOB_SEEKER', 'ENTERPRISE'],
          titleByRole: { JOB_SEEKER: '我的投递与面试进度', ENTERPRISE: '面试与人才库' }
        }
      },
      {
        path: 'risk-community',
        name: 'RiskCommunity',
        component: () => import('../views/RiskCommunity.vue'),
        meta: {
          roles: ['JOB_SEEKER', 'ENTERPRISE', 'ADMIN'],
          titleByRole: {
            JOB_SEEKER: '防骗话术检测与避雷社区',
            ENTERPRISE: '避雷社区与企业申诉',
            ADMIN: '虚假招聘复核与申诉裁决'
          }
        }
      },
      {
        path: 'ai-chat',
        name: 'AiChat',
        component: () => import('../views/AiCareerChat.vue'),
        meta: {
          roles: ['JOB_SEEKER'],
          titleByRole: { JOB_SEEKER: 'AI 多轮求职问答助手' }
        }
      },
      {
        path: 'direct-chat',
        name: 'DirectChat',
        component: () => import('../views/DirectChat.vue'),
        meta: {
          roles: ['JOB_SEEKER', 'ENTERPRISE'],
          titleByRole: {
            JOB_SEEKER: '人企直聊（AI 定制打招呼 + 防骗检测）',
            ENTERPRISE: '人企直聊（直连候选人 + AI 邀约话术）'
          }
        }
      },
      {
        path: 'enterprise-audit',
        name: 'EnterpriseAudit',
        component: () => import('../views/EnterpriseAudit.vue'),
        meta: {
          roles: ['ENTERPRISE', 'ADMIN'],
          titleByRole: { ENTERPRISE: '企业资质认证', ADMIN: '企业资质审核' }
        }
      }
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to, from, next) => {
  const token = localStorage.getItem('token')
  const userInfo = JSON.parse(localStorage.getItem('userInfo') || 'null')
  const role = userInfo?.role

  if (to.path !== '/login' && !token) {
    next('/login')
    return
  }

  if (role === 'JOB_SEEKER' && to.path === '/matches') {
    return next({ path: '/jobs', query: { ...to.query, sort: 'match' }, replace: true })
  }
  const allowedRoles = to.meta?.roles
  if (allowedRoles && role && !allowedRoles.includes(role)) {
    ElMessage.warning('当前角色无权访问该模块，已返回专属首页')
    next(getHomePathByRole(role))
    return
  }

  next()
})

export default router
