<template>
  <div class="direct-chat-page">
    <el-row :gutter="16" style="height: calc(100vh - 110px); min-height: 560px;">
      <!-- 左侧：人企直聊会话列表 -->
      <el-col :span="7" style="height: 100%;">
        <el-card class="full-height-card" body-style="padding: 12px; height: calc(100% - 57px); overflow-y: auto;">
          <template #header>
            <div style="display:flex;justify-content:space-between;align-items:center;">
              <span style="font-weight:600;color:#0f172a;">💬 沟通会话（{{ conversations.length }}）</span>
              <el-button size="small" link type="primary" @click="loadConversations(false)">刷新</el-button>
            </div>
          </template>

          <el-empty v-if="conversations.length === 0" description="暂无直聊会话，去岗位列表或匹配榜点击「立即沟通」吧" :image-size="72" />

          <div
            v-for="c in conversations"
            :key="convKey(c)"
            class="conv-item"
            :class="{ active: activeConv && convKey(activeConv) === convKey(c) }"
            @click="selectConversation(c)"
          >
            <div class="conv-avatar" :class="c.peerRole === 'ENTERPRISE' ? 'hr-avatar' : 'seeker-avatar'">
              {{ (c.peerName || '用').slice(0, 1) }}
            </div>
            <div class="conv-body">
              <div class="conv-top">
                <span class="conv-name">{{ c.peerName }}</span>
                <el-tag size="small" :type="c.peerRole === 'ENTERPRISE' ? 'primary' : 'success'" effect="plain">
                  {{ c.peerRole === 'ENTERPRISE' ? 'HR' : '求职者' }}
                </el-tag>
                <span class="conv-time">{{ formatShortTime(c.lastTime) }}</span>
              </div>
              <div v-if="c.jobTitle" class="conv-job">
                {{ c.jobTitle }}<span v-if="c.salaryRange"> · {{ c.salaryRange }}</span>
              </div>
              <div class="conv-bottom">
                <span class="conv-preview">{{ c.lastMessage || '点击右侧「AI 生成打招呼语」开启沟通' }}</span>
                <el-badge v-if="c.unreadCount > 0" :value="c.unreadCount" :max="99" />
              </div>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 右侧：左右气泡聊天主窗口 -->
      <el-col :span="17" style="height: 100%;">
        <el-card class="full-height-card" body-style="padding: 0; height: 100%; display: flex; flex-direction: column;">
          <template v-if="activeConv">
            <!-- 顶部：对方信息 + 岗位上下文 + 整段防骗体检 -->
            <div class="chat-header">
              <div>
                <div style="display:flex;align-items:center;gap:8px;">
                  <span style="font-size:16px;font-weight:700;color:#0f172a;">{{ activeConv.peerName }}</span>
                  <el-tag size="small" :type="activeConv.peerRole === 'ENTERPRISE' ? 'primary' : 'success'">
                    {{ activeConv.peerRole === 'ENTERPRISE' ? '招聘企业 HR' : '求职者' }}
                  </el-tag>
                  <span v-if="activeConv.companyName" style="font-size:13px;color:#64748b;">
                    {{ activeConv.companyName }}
                  </span>
                </div>
                <div v-if="activeConv.jobTitle" class="job-banner">
                  <span>沟通岗位：<strong>{{ activeConv.jobTitle }}</strong></span>
                  <span v-if="activeConv.jobCity" class="dot">·</span>
                  <span v-if="activeConv.jobCity">{{ activeConv.jobCity }}</span>
                  <span v-if="activeConv.salaryRange" class="dot">·</span>
                  <span v-if="activeConv.salaryRange" style="color:#ea580c;font-weight:600;">{{ activeConv.salaryRange }}</span>
                </div>
              </div>
              <div style="display:flex;gap:8px;align-items:center;">
                <el-button
                  size="small"
                  type="warning"
                  plain
                  :loading="batchRiskLoading"
                  @click="checkAllPeerMessages"
                >
                  🛡️ 一键 AI 防骗体检
                </el-button>
                <el-button size="small" @click="refreshActiveMessages">刷新</el-button>
              </div>
            </div>

            <!-- 中间：消息气泡流 -->
            <div ref="msgContainerRef" class="chat-messages">
              <div v-if="messages.length === 0" class="empty-chat-tip">
                <div style="font-size:15px;font-weight:600;color:#334155;margin-bottom:6px;">
                  已建立人企直聊通道 👋
                </div>
                <div style="font-size:13px;color:#64748b;">
                  试试下方「✨ AI 生成打招呼语」，DeepSeek 将结合简历亮点与岗位要求为你定制高回复率开场白！
                </div>
              </div>

              <div
                v-for="m in messages"
                :key="m.id"
                class="msg-row"
                :class="m.msgType === 'RECALLED' ? 'recalled' : (isMine(m) ? 'mine' : 'peer')"
              >
                <div v-if="m.msgType === 'RECALLED'" class="recalled-notice">
                  {{ isMine(m) ? '你撤回了一条消息' : `${m.senderName || activeConv.peerName || '对方'}撤回了一条消息` }}
                </div>

                <template v-else>
                  <div class="msg-avatar" :class="isMine(m) ? 'my-avatar' : 'other-avatar'">
                    {{ (isMine(m) ? myName : (m.senderName || activeConv.peerName || '对')).slice(0, 1) }}
                  </div>

                  <div class="msg-content-wrap">
                    <div class="msg-meta">
                      <span>{{ isMine(m) ? '我' : (m.senderName || activeConv.peerName) }}</span>
                      <span class="meta-time">{{ formatFullTime(m.createdAt) }}</span>
                    </div>

                    <div class="msg-bubble" :class="isMine(m) ? 'bubble-mine' : 'bubble-peer'">
                      {{ m.content }}
                    </div>

                    <!-- 自己发的消息：显示已读 / 未读状态 + 3分钟内可撤回 -->
                    <div v-if="isMine(m)" class="read-status">
                      <el-button
                        v-if="canRecall(m)"
                        size="small"
                        link
                        type="info"
                        :loading="recallingMsgId === m.id"
                        style="font-size:11px;padding:0;height:auto;margin-right:8px;"
                        @click="recallMessage(m)"
                      >
                        撤回
                      </el-button>
                      <span :class="m.isRead === 1 ? 'status-read' : 'status-unread'">
                        {{ m.isRead === 1 ? '✓ 已读' : '未读' }}
                      </span>
                    </div>

                    <!-- 对方发的消息：提供一键 AI 防骗检测按钮 + 鉴定结果徽章 -->
                    <div v-else class="peer-actions">
                      <el-button
                        size="small"
                        link
                        type="warning"
                        :loading="checkingMsgId === m.id"
                        @click="checkSingleMessageRisk(m)"
                      >
                        🛡️ 一键 AI 防骗检测
                      </el-button>

                      <el-tag
                        v-if="riskResults[m.id]"
                        size="small"
                        :type="riskTagType(riskResults[m.id].aiRiskLevel)"
                        effect="dark"
                        style="cursor:pointer;"
                        @click="openRiskDialog(riskResults[m.id])"
                      >
                        {{ riskLevelText(riskResults[m.id].aiRiskLevel) }} ({{ riskResults[m.id].aiRiskScore }}分) · 查看详情
                      </el-tag>
                    </div>
                  </div>
                </template>
              </div>
            </div>

            <!-- 底部：AI 定制打招呼语工具栏 + 输入框 -->
            <div class="chat-composer">
              <div class="composer-toolbar">
                <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
                  <el-button
                    type="warning"
                    size="small"
                    :loading="aiGenerating"
                    @click="generateAiGreeting"
                  >
                    ✨ AI 生成打招呼语
                  </el-button>
                  <el-select v-model="greetingStyle" size="small" style="width:118px;">
                    <el-option label="专业干练" value="PROFESSIONAL" />
                    <el-option label="热情诚恳" value="ENTHUSIASTIC" />
                    <el-option label="简明直接" value="CONCISE" />
                    <el-option label="我的自定义" value="CUSTOM" />
                  </el-select>
                  <el-button
                    size="small"
                    type="primary"
                    plain
                    @click="openCustomGreetingDialog"
                  >
                    📝 自定义开场白 ({{ customGreetings.length }})
                  </el-button>
                  <el-select
                    v-if="role === 'JOB_SEEKER' && myResumes.length > 0"
                    v-model="selectedResumeId"
                    size="small"
                    placeholder="选择参考简历"
                    style="width:190px;"
                  >
                    <el-option
                      v-for="r in myResumes"
                      :key="r.id"
                      :label="`${r.candidateName || '简历'} - ${r.fileName}`"
                      :value="r.id"
                    />
                  </el-select>
                  <el-tag v-if="aiGreetingSource" size="small" type="info" effect="plain">
                    {{ aiGreetingSource === 'DEEPSEEK' ? 'DeepSeek 实时定制' : (aiGreetingSource === 'CUSTOM' ? '我的自定义开场白' : '本地智能模板定制') }}
                  </el-tag>
                </div>
                <span style="font-size:12px;color:#94a3b8;">Enter 发送 / Shift+Enter 换行</span>
              </div>

              <div class="composer-input-row">
                <el-input
                  v-model="inputText"
                  type="textarea"
                  :rows="3"
                  resize="none"
                  placeholder="输入消息与对方直接沟通，或点击上方「✨ AI 生成打招呼语」一键生成高回复率开场白..."
                  @keydown="handleKeydown"
                />
                <el-button
                  type="primary"
                  style="height:74px;width:92px;font-size:15px;"
                  :loading="sending"
                  @click="sendMessage"
                >
                  发送
                </el-button>
              </div>
            </div>
          </template>

          <div v-else style="flex:1;display:flex;align-items:center;justify-content:center;">
            <el-empty description="请选择左侧会话，或从岗位列表 / 候选人匹配榜点击「立即沟通」" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <!-- AI 防骗检测报告弹窗 -->
    <el-dialog v-model="riskDialogVisible" title="🛡️ AI 招聘防骗风控鉴定报告" width="560px">
      <div v-if="activeRiskReport">
        <el-alert
          :title="`风险等级：${riskLevelText(activeRiskReport.aiRiskLevel)}（风险评分 ${activeRiskReport.aiRiskScore} / 100）`"
          :type="riskAlertType(activeRiskReport.aiRiskLevel)"
          show-icon
          :closable="false"
          style="margin-bottom:14px;"
        />

        <div style="margin-bottom:12px;">
          <div style="font-size:13px;color:#64748b;margin-bottom:4px;">风险评分进度：</div>
          <el-progress
            :percentage="activeRiskReport.aiRiskScore || 0"
            :status="activeRiskReport.aiRiskLevel === 'HIGH' ? 'exception' : (activeRiskReport.aiRiskLevel === 'MEDIUM' ? 'warning' : 'success')"
            :stroke-width="14"
          />
        </div>

        <div style="margin-bottom:12px;">
          <div style="font-size:13px;color:#64748b;margin-bottom:6px;">命中风险特征：</div>
          <template v-if="parseFlags(activeRiskReport.riskFlagsJson).length">
            <el-tag
              v-for="f in parseFlags(activeRiskReport.riskFlagsJson)"
              :key="f"
              type="danger"
              effect="light"
              style="margin:0 6px 6px 0;"
            >
              {{ f }}
            </el-tag>
          </template>
          <el-tag v-else type="success" effect="plain">未命中高危欺诈特征词</el-tag>
        </div>

        <div style="margin-bottom:12px;">
          <div style="font-size:13px;color:#64748b;margin-bottom:4px;">风控引擎分析与防骗建议：</div>
          <div style="padding:10px 12px;background:#f8fafc;border-radius:6px;border:1px solid #e2e8f0;line-height:1.65;color:#1e293b;font-size:14px;">
            {{ activeRiskReport.aiAnalysis }}
          </div>
        </div>

        <div style="font-size:12px;color:#64748b;">
          注：本次检测记录已同步写入平台风控审计日志（高危话术将自动进入管理员人工复核队列）。
        </div>
      </div>

      <template #footer>
        <el-button
          v-if="activeRiskReport && activeRiskReport.aiRiskLevel !== 'LOW'"
          type="danger"
          plain
          @click="goRiskCommunity"
        >
          前往避雷社区曝光
        </el-button>
        <el-button type="primary" @click="riskDialogVisible = false">我知道了</el-button>
      </template>
    </el-dialog>

    <!-- 双方自定义开场白管理弹窗 -->
    <el-dialog v-model="customDialogVisible" title="📝 我的自定义开场白（个人专属常用语）" width="600px">
      <div style="margin-bottom:12px;">
        <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:6px;">
          <span style="font-size:13px;color:#475569;">
            {{ editingCustomIndex >= 0 ? '编辑开场白' : '新增开场白' }}
            <span style="color:#94a3b8;font-size:12px;">（支持占位符 {对方}、{岗位} 自动替换）</span>
          </span>
          <el-button v-if="inputText.trim()" size="small" link type="primary" @click="customDraftText = inputText.trim()">
            从当前输入框导入
          </el-button>
        </div>
        <el-input
          v-model="customDraftText"
          type="textarea"
          :rows="3"
          maxlength="300"
          show-word-limit
          :placeholder="role === 'ENTERPRISE'
            ? '例如：{对方}你好！看到你的简历与我们「{岗位}」非常匹配，方便发一份最新作品集或约时间聊一下吗？'
            : '例如：{对方}您好！我对贵司「{岗位}」很感兴趣，具备扎实的项目实战经验，期待进一步沟通！'"
        />
        <div style="margin-top:8px;display:flex;justify-content:flex-end;gap:8px;">
          <el-button v-if="editingCustomIndex >= 0" size="small" @click="cancelEditCustom">取消编辑</el-button>
          <el-button type="primary" size="small" @click="saveCustomGreeting">
            {{ editingCustomIndex >= 0 ? '保存修改' : '添加到我的开场白' }}
          </el-button>
        </div>
      </div>

      <el-divider style="margin:12px 0;" />

      <div style="max-height:260px;overflow-y:auto;">
        <el-empty v-if="customGreetings.length === 0" description="暂无自定义开场白，在上方输入一条保存即可随时一键使用" :image-size="56" />
        <div
          v-for="(item, idx) in customGreetings"
          :key="idx"
          style="padding:10px 12px;border:1px solid #e2e8f0;border-radius:8px;background:#f8fafc;margin-bottom:8px;"
        >
          <div style="font-size:13px;color:#1e293b;line-height:1.6;white-space:pre-wrap;word-break:break-word;">
            {{ item }}
          </div>
          <div style="margin-top:6px;display:flex;justify-content:flex-end;gap:8px;">
            <el-button size="small" type="success" plain @click="useCustomGreeting(item)">一键填入</el-button>
            <el-button size="small" type="primary" link @click="startEditCustom(idx)">编辑</el-button>
            <el-button size="small" type="danger" link @click="deleteCustomGreeting(idx)">删除</el-button>
          </div>
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const currentUserId = computed(() => userStore.userInfo?.userId)
const myName = computed(() => userStore.userInfo?.realName || userStore.userInfo?.username || '我')
const role = computed(() => userStore.role)

const conversations = ref([])
const activeConv = ref(null)
const messages = ref([])
const inputText = ref('')
const sending = ref(false)
const nextMsgType = ref('TEXT')
const msgContainerRef = ref(null)

// AI 打招呼语相关
const aiGenerating = ref(false)
const greetingStyle = ref('PROFESSIONAL')
const aiGreetingSource = ref('')
const myResumes = ref([])
const selectedResumeId = ref(null)

// 双方自定义开场白相关（按用户独立持久化）
const customDialogVisible = ref(false)
const customGreetings = ref([])
const customDraftText = ref('')
const editingCustomIndex = ref(-1)
let lastCustomPickIdx = -1

const customStorageKey = () => `direct_chat_custom_greetings_${currentUserId.value || 'guest'}`

const loadCustomGreetings = () => {
  try {
    const raw = localStorage.getItem(customStorageKey())
    const arr = raw ? JSON.parse(raw) : []
    customGreetings.value = Array.isArray(arr) ? arr : []
  } catch {
    customGreetings.value = []
  }
}

const persistCustomGreetings = () => {
  localStorage.setItem(customStorageKey(), JSON.stringify(customGreetings.value))
}

const renderCustomPlaceholders = (tpl) => {
  const peer = activeConv.value?.peerName || (role.value === 'ENTERPRISE' ? '同学' : '您好')
  const job = activeConv.value?.jobTitle || '目标岗位'
  return String(tpl || '').replace(/\{对方\}/g, peer).replace(/\{岗位\}/g, job)
}

const openCustomGreetingDialog = () => {
  editingCustomIndex.value = -1
  customDraftText.value = ''
  customDialogVisible.value = true
}

const saveCustomGreeting = () => {
  const text = customDraftText.value.trim()
  if (!text) {
    ElMessage.warning('请输入开场白内容')
    return
  }
  if (editingCustomIndex.value >= 0) {
    customGreetings.value[editingCustomIndex.value] = text
    editingCustomIndex.value = -1
    ElMessage.success('自定义开场白已更新')
  } else {
    customGreetings.value.unshift(text)
    ElMessage.success('已添加到我的自定义开场白')
  }
  customDraftText.value = ''
  persistCustomGreetings()
}

const startEditCustom = (idx) => {
  editingCustomIndex.value = idx
  customDraftText.value = customGreetings.value[idx]
}

const cancelEditCustom = () => {
  editingCustomIndex.value = -1
  customDraftText.value = ''
}

const deleteCustomGreeting = (idx) => {
  customGreetings.value.splice(idx, 1)
  if (editingCustomIndex.value === idx) cancelEditCustom()
  persistCustomGreetings()
  ElMessage.success('已删除该条自定义开场白')
}

const useCustomGreeting = (tpl) => {
  inputText.value = renderCustomPlaceholders(tpl)
  aiGreetingSource.value = 'CUSTOM'
  nextMsgType.value = 'TEXT'
  customDialogVisible.value = false
  ElMessage.success('已填入自定义开场白，可直接修改或发送')
}

// 消息撤回相关（3分钟内有效）
const recallingMsgId = ref(null)
const nowTs = ref(Date.now())

// AI 防骗检测相关
const checkingMsgId = ref(null)
const batchRiskLoading = ref(false)
const riskResults = ref({})
const riskDialogVisible = ref(false)
const activeRiskReport = ref(null)

let pollTimer = null

const convKey = (c) => `${c.peerUserId}:${c.jobId || 0}`
const isMine = (m) => Number(m.senderId) === Number(currentUserId.value)

const parseDateMs = (t) => {
  if (!t) return 0
  const normalized = String(t).replace(' ', 'T')
  const ms = Date.parse(normalized)
  return Number.isNaN(ms) ? 0 : ms
}

const canRecall = (m) => {
  if (!isMine(m) || m.msgType === 'RECALLED') return false
  const sentMs = parseDateMs(m.createdAt)
  if (!sentMs) return false
  return nowTs.value - sentMs <= 3 * 60 * 1000
}

const recallMessage = async (m) => {
  recallingMsgId.value = m.id
  try {
    const updated = await http.post(`/direct-chat/messages/${m.id}/recall`)
    const idx = messages.value.findIndex((item) => item.id === m.id)
    if (idx !== -1) {
      messages.value[idx] = updated
    }
    ElMessage.success('消息已撤回')
    await loadConversations(true)
  } finally {
    recallingMsgId.value = null
  }
}

const formatShortTime = (t) => {
  if (!t) return ''
  const s = String(t).replace('T', ' ')
  return s.length >= 16 ? s.slice(5, 16) : s
}

const formatFullTime = (t) => {
  if (!t) return ''
  return String(t).replace('T', ' ').slice(0, 19)
}

const parseFlags = (json) => {
  try { return JSON.parse(json || '[]') } catch { return [] }
}

const riskTagType = (level) => ({ HIGH: 'danger', MEDIUM: 'warning', LOW: 'success' }[level] || 'info')
const riskAlertType = (level) => ({ HIGH: 'error', MEDIUM: 'warning', LOW: 'success' }[level] || 'info')
const riskLevelText = (level) => ({ HIGH: '高危预警', MEDIUM: '中风险提示', LOW: '安全通过' }[level] || level)

const scrollToBottom = async () => {
  await nextTick()
  if (msgContainerRef.value) {
    msgContainerRef.value.scrollTop = msgContainerRef.value.scrollHeight
  }
}

const loadMyResumes = async () => {
  if (role.value === 'JOB_SEEKER') {
    myResumes.value = await http.get('/resumes')
    if (myResumes.value.length > 0 && !selectedResumeId.value) {
      selectedResumeId.value = myResumes.value[0].id
    }
  }
}

const loadConversations = async (silent = false) => {
  const list = await http.get('/direct-chat/conversations')
  // 若当前有尚未发消息的草稿会话，保留在列表顶部
  if (activeConv.value && activeConv.value._isDraft) {
    const exists = list.some((c) => convKey(c) === convKey(activeConv.value))
    if (!exists) {
      list.unshift(activeConv.value)
    } else {
      activeConv.value._isDraft = false
    }
  }
  conversations.value = list

  if (!silent && !activeConv.value && conversations.value.length > 0) {
    await selectConversation(conversations.value[0])
  }
}

const selectConversation = async (conv) => {
  activeConv.value = conv
  aiGreetingSource.value = ''
  if (conv.resumeId && role.value === 'JOB_SEEKER') {
    selectedResumeId.value = conv.resumeId
  }
  const prevLen = messages.value.length
  messages.value = await http.get('/direct-chat/messages', {
    params: { peerUserId: conv.peerUserId, jobId: conv.jobId || undefined }
  })
  conv.unreadCount = 0
  if (messages.value.length !== prevLen || prevLen === 0) {
    await scrollToBottom()
  }
}

const refreshActiveMessages = async () => {
  if (!activeConv.value) return
  const prevLastId = messages.value.length ? messages.value[messages.value.length - 1].id : null
  const fresh = await http.get('/direct-chat/messages', {
    params: { peerUserId: activeConv.value.peerUserId, jobId: activeConv.value.jobId || undefined }
  })
  messages.value = fresh
  activeConv.value.unreadCount = 0
  const newLastId = fresh.length ? fresh[fresh.length - 1].id : null
  if (newLastId !== prevLastId) {
    await scrollToBottom()
  }
}

const initFromRouteQuery = async () => {
  const peerUserId = route.query.peerUserId ? Number(route.query.peerUserId) : null
  const jobId = route.query.jobId ? Number(route.query.jobId) : null
  const resumeId = route.query.resumeId ? Number(route.query.resumeId) : null
  if (!peerUserId) return

  const targetKey = `${peerUserId}:${jobId || 0}`
  const existing = conversations.value.find((c) => convKey(c) === targetKey)
  if (existing) {
    if (resumeId) existing.resumeId = resumeId
    await selectConversation(existing)
    return
  }

  try {
    const meta = await http.get('/direct-chat/context', {
      params: { peerUserId, jobId: jobId || undefined, resumeId: resumeId || undefined }
    })
    const draftConv = {
      ...meta,
      lastMessage: '',
      lastTime: '',
      unreadCount: 0,
      _isDraft: true
    }
    conversations.value.unshift(draftConv)
    await selectConversation(draftConv)
  } catch {
    // 错误已由 http 拦截器提示
  }
}

const generateAiGreeting = async () => {
  if (!activeConv.value) return
  if (greetingStyle.value === 'CUSTOM') {
    if (customGreetings.value.length === 0) {
      ElMessage.info('你还没有保存自定义开场白，请先添加一条吧')
      openCustomGreetingDialog()
      return
    }
    const len = customGreetings.value.length
    let idx = Math.floor(Math.random() * len)
    if (len > 1 && idx === lastCustomPickIdx) {
      idx = (idx + 1) % len
    }
    lastCustomPickIdx = idx
    inputText.value = renderCustomPlaceholders(customGreetings.value[idx])
    aiGreetingSource.value = 'CUSTOM'
    nextMsgType.value = 'TEXT'
    ElMessage.success('已随机填入一条你的自定义开场白')
    return
  }
  aiGenerating.value = true
  try {
    const res = await http.post('/direct-chat/ai-greeting', {
      peerUserId: activeConv.value.peerUserId,
      jobId: activeConv.value.jobId,
      resumeId: role.value === 'JOB_SEEKER' ? (selectedResumeId.value || activeConv.value.resumeId) : activeConv.value.resumeId,
      style: greetingStyle.value
    })
    inputText.value = res.greeting || ''
    aiGreetingSource.value = res.source || ''
    nextMsgType.value = 'AI_GREETING'
    ElMessage.success('已为你定制高回复率打招呼语，可直接修改或发送')
  } finally {
    aiGenerating.value = false
  }
}

const sendMessage = async () => {
  if (!activeConv.value || !inputText.value.trim()) return
  const content = inputText.value.trim()
  const msgType = nextMsgType.value
  sending.value = true
  try {
    const saved = await http.post('/direct-chat/messages', {
      receiverId: activeConv.value.peerUserId,
      jobId: activeConv.value.jobId,
      resumeId: role.value === 'JOB_SEEKER' ? (selectedResumeId.value || activeConv.value.resumeId) : activeConv.value.resumeId,
      content,
      msgType
    })
    inputText.value = ''
    nextMsgType.value = 'TEXT'
    aiGreetingSource.value = ''
    activeConv.value._isDraft = false
    messages.value.push(saved)
    await scrollToBottom()
    await loadConversations(true)
  } finally {
    sending.value = false
  }
}

const handleKeydown = (e) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}

const checkSingleMessageRisk = async (msg) => {
  checkingMsgId.value = msg.id
  try {
    const report = await http.post('/direct-chat/risk-check', {
      messageId: msg.id,
      contentText: msg.content
    })
    riskResults.value = { ...riskResults.value, [msg.id]: report }
    openRiskDialog(report)
  } finally {
    checkingMsgId.value = null
  }
}

const checkAllPeerMessages = async () => {
  const peerTexts = messages.value
    .filter((m) => !isMine(m) && m.msgType !== 'RECALLED')
    .map((m) => m.content)
  if (peerTexts.length === 0) {
    ElMessage.info('当前对话中暂无对方发言可供检测')
    return
  }
  batchRiskLoading.value = true
  try {
    const report = await http.post('/direct-chat/risk-check', {
      contentText: peerTexts.join('\n')
    })
    openRiskDialog(report)
  } finally {
    batchRiskLoading.value = false
  }
}

const openRiskDialog = (report) => {
  activeRiskReport.value = report
  riskDialogVisible.value = true
}

const goRiskCommunity = () => {
  riskDialogVisible.value = false
  router.push('/risk-community')
}

onMounted(async () => {
  loadCustomGreetings()
  await loadMyResumes()
  await loadConversations(true)
  if (route.query.peerUserId) {
    await initFromRouteQuery()
  } else if (conversations.value.length > 0) {
    await selectConversation(conversations.value[0])
  }

  pollTimer = setInterval(async () => {
    nowTs.value = Date.now()
    try {
      await loadConversations(true)
      if (activeConv.value && !activeConv.value._isDraft) {
        await refreshActiveMessages()
      }
    } catch {
      // 静默忽略轮询异常
    }
  }, 4000)
})

watch(() => [route.query.peerUserId, route.query.jobId, route.query.resumeId], () => {
  if (route.query.peerUserId) {
    initFromRouteQuery()
  }
})

onUnmounted(() => {
  if (pollTimer) clearInterval(pollTimer)
})
</script>

<style scoped>
.full-height-card {
  height: 100%;
  display: flex;
  flex-direction: column;
}
.conv-item {
  display: flex;
  gap: 10px;
  padding: 12px 10px;
  border-radius: 10px;
  cursor: pointer;
  margin-bottom: 8px;
  border: 1px solid transparent;
  background: #f8fafc;
  transition: all 0.18s;
}
.conv-item:hover {
  background: #f1f5f9;
}
.conv-item.active {
  background: #eff6ff;
  border-color: #93c5fd;
}
.conv-avatar {
  width: 40px;
  height: 40px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-weight: 700;
  font-size: 16px;
  flex-shrink: 0;
}
.hr-avatar { background: linear-gradient(135deg, #2563eb, #0ea5e9); }
.seeker-avatar { background: linear-gradient(135deg, #10b981, #14b8a6); }
.conv-body {
  flex: 1;
  min-width: 0;
}
.conv-top {
  display: flex;
  align-items: center;
  gap: 6px;
}
.conv-name {
  font-weight: 600;
  color: #0f172a;
  font-size: 14px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conv-time {
  margin-left: auto;
  font-size: 11px;
  color: #94a3b8;
  flex-shrink: 0;
}
.conv-job {
  font-size: 12px;
  color: #2563eb;
  margin-top: 3px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.conv-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
  margin-top: 4px;
}
.conv-preview {
  font-size: 12px;
  color: #64748b;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}
.chat-header {
  padding: 14px 18px;
  border-bottom: 1px solid #e2e8f0;
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: #ffffff;
}
.job-banner {
  margin-top: 5px;
  font-size: 13px;
  color: #475569;
  display: flex;
  align-items: center;
  gap: 6px;
}
.dot { color: #cbd5e1; }
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: 18px 20px;
  background: #f8fafc;
}
.empty-chat-tip {
  text-align: center;
  padding: 40px 20px;
  background: #ffffff;
  border: 1px dashed #cbd5e1;
  border-radius: 10px;
  margin-top: 24px;
}
.msg-row {
  display: flex;
  gap: 10px;
  margin-bottom: 18px;
  align-items: flex-start;
}
.msg-row.mine {
  flex-direction: row-reverse;
}
.msg-row.recalled {
  justify-content: center;
  margin-bottom: 14px;
}
.recalled-notice {
  font-size: 12px;
  color: #94a3b8;
  background: #f1f5f9;
  padding: 4px 12px;
  border-radius: 999px;
}
.msg-avatar {
  width: 34px;
  height: 34px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  color: #fff;
  font-size: 14px;
  font-weight: 700;
  flex-shrink: 0;
}
.my-avatar { background: #2563eb; }
.other-avatar { background: #0f172a; }
.msg-content-wrap {
  max-width: 72%;
  display: flex;
  flex-direction: column;
}
.msg-row.mine .msg-content-wrap {
  align-items: flex-end;
}
.msg-meta {
  font-size: 12px;
  color: #64748b;
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  gap: 6px;
}
.meta-time {
  font-size: 11px;
  color: #94a3b8;
}
.msg-bubble {
  padding: 10px 14px;
  border-radius: 12px;
  line-height: 1.65;
  font-size: 14px;
  white-space: pre-wrap;
  word-break: break-word;
}
.bubble-mine {
  background: linear-gradient(135deg, #2563eb, #1d4ed8);
  color: #ffffff;
  border-top-right-radius: 3px;
}
.bubble-peer {
  background: #ffffff;
  color: #1e293b;
  border: 1px solid #e2e8f0;
  border-top-left-radius: 3px;
}
.read-status {
  margin-top: 4px;
  font-size: 11px;
}
.status-read { color: #10b981; font-weight: 500; }
.status-unread { color: #94a3b8; }
.peer-actions {
  margin-top: 4px;
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.chat-composer {
  padding: 12px 16px 14px;
  border-top: 1px solid #e2e8f0;
  background: #ffffff;
}
.composer-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
  gap: 8px;
  flex-wrap: wrap;
}
.composer-input-row {
  display: flex;
  gap: 10px;
  align-items: flex-end;
}
</style>
