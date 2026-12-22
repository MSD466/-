<template>
  <el-row :gutter="16">
    <el-col :span="6">
      <el-card>
        <template #header>
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span>咨询会话</span>
            <el-button type="primary" size="small" @click="newSession">新建</el-button>
          </div>
        </template>
        <div
          v-for="s in sessions"
          :key="s.id"
          @click="selectSession(s.id)"
          :style="{
            padding: '10px 12px', borderRadius: '6px', cursor: 'pointer', marginBottom: '6px',
            background: activeSessionId === s.id ? '#e0f2fe' : '#f8fafc'
          }"
        >
          {{ s.title }}
        </div>
      </el-card>
    </el-col>

    <el-col :span="18">
      <el-card>
        <template #header><span>DeepSeek AI 多轮求职问答助手（简历优化 / 面试辅导 / 防骗咨询）</span></template>
        <div style="height:420px;overflow-y:auto;padding:12px;background:#f8fafc;border-radius:8px;margin-bottom:12px;">
          <div v-for="m in messages" :key="m.id" :style="{ textAlign: m.role === 'user' ? 'right' : 'left', marginBottom: '12px' }">
            <div :style="{
              display: 'inline-block', maxWidth: '78%', padding: '10px 14px', borderRadius: '10px',
              whiteSpace: 'pre-wrap', textAlign: 'left', lineHeight: 1.6, fontSize: '14px',
              background: m.role === 'user' ? '#2563eb' : '#ffffff',
              color: m.role === 'user' ? '#ffffff' : '#1e293b',
              border: m.role === 'user' ? 'none' : '1px solid #e2e8f0'
            }">
              {{ m.content }}
            </div>
          </div>
        </div>
        <div style="display:flex;gap:10px;">
          <el-input v-model="inputText" placeholder="例如：帮我优化Java后端简历的项目描述，或模拟Spring Boot面试题..." @keyup.enter="send" />
          <el-button type="primary" :loading="sending" @click="send">发送</el-button>
        </div>
      </el-card>
    </el-col>
  </el-row>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import http from '../api/http'

const sessions = ref([])
const activeSessionId = ref(null)
const messages = ref([])
const inputText = ref('')
const sending = ref(false)

const loadSessions = async () => {
  sessions.value = await http.get('/chat/sessions')
  if (sessions.value.length === 0) {
    await newSession()
  } else {
    await selectSession(sessions.value[0].id)
  }
}

const newSession = async () => {
  const s = await http.post('/chat/sessions', { title: `求职咨询 #${sessions.value.length + 1}` })
  sessions.value.unshift(s)
  await selectSession(s.id)
}

const selectSession = async (id) => {
  activeSessionId.value = id
  messages.value = await http.get(`/chat/sessions/${id}/messages`)
}

const send = async () => {
  if (!inputText.value.trim() || !activeSessionId.value) return
  const text = inputText.value
  inputText.value = ''
  sending.value = true
  try {
    await http.post(`/chat/sessions/${activeSessionId.value}/messages`, { content: text })
    messages.value = await http.get(`/chat/sessions/${activeSessionId.value}/messages`)
  } finally { sending.value = false }
}

onMounted(loadSessions)
</script>
