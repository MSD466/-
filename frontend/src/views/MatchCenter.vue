<template>
  <div>
    <!-- 企业端专属：按岗位排序候选人 -->
    <el-card v-if="role === 'ENTERPRISE'" style="margin-bottom:16px;">
      <div style="display:flex;gap:12px;flex-wrap:wrap;align-items:center;">
        <el-select v-model="selectedJobId" placeholder="选择本企业岗位" style="width:280px;">
          <el-option v-for="j in jobs" :key="j.id" :label="`${j.title} (${j.city})`" :value="j.id" />
        </el-select>
        <el-button type="primary" :loading="running" @click="rankForJob">按岗位匹配并排序候选人</el-button>
      </div>
    </el-card>

    <!-- 求职者专属：按我的简历推荐岗位 -->
    <el-card v-if="role === 'JOB_SEEKER'" style="margin-bottom:16px;">
      <div style="display:flex;gap:12px;flex-wrap:wrap;align-items:center;">
        <el-select v-model="selectedResumeId" placeholder="选择我的简历" style="width:280px;">
          <el-option v-for="r in resumes" :key="r.id" :label="`${r.candidateName} - ${r.fileName}`" :value="r.id" />
        </el-select>
        <el-button type="success" :loading="running" @click="recommendForResume">为我的简历智能推荐契合岗位</el-button>
      </div>
    </el-card>

    <!-- 管理员专属：全局匹配质量监管提示 -->
    <el-alert
      v-if="role === 'ADMIN'"
      title="平台监管视图：可查看全平台人岗匹配评分、规则/语义分布以及企业 HR 人工反馈校准情况"
      type="info"
      show-icon
      :closable="false"
      style="margin-bottom:16px;"
    />

    <el-card>
      <el-table :data="matches" stripe border>
        <el-table-column v-if="role !== 'JOB_SEEKER'" prop="candidateName" label="候选人" width="100" />
        <el-table-column prop="jobTitle" label="匹配岗位" width="190" />
        <el-table-column label="综合匹配分" width="120" sortable prop="totalScore">
          <template #default="{ row }">
            <el-tag :type="row.totalScore >= 85 ? 'success' : (row.totalScore >= 70 ? 'primary' : 'warning')" effect="dark">
              {{ row.calibratedScore ?? row.totalScore }} 分
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="规则 / 语义" width="125">
          <template #default="{ row }">{{ row.ruleScore }} / {{ row.semanticScore }}</template>
        </el-table-column>
        <el-table-column label="命中 / 缺失技能" width="220">
          <template #default="{ row }">
            <div>
              <el-tag v-for="s in parseJson(row.matchedSkillsJson)" :key="'m'+s" size="small" type="success" style="margin:2px;">{{ s }}</el-tag>
              <el-tag v-for="s in parseJson(row.missingSkillsJson)" :key="'x'+s" size="small" type="danger" effect="plain" style="margin:2px;">缺:{{ s }}</el-tag>
            </div>
          </template>
        </el-table-column>
        <el-table-column prop="explanation" label="可解释推荐理由" min-width="280" show-overflow-tooltip />
        <el-table-column v-if="role !== 'JOB_SEEKER'" label="人工反馈状态" width="110">
          <template #default="{ row }">
            <el-tag :type="row.humanFeedback === 'ACCURATE' ? 'success' : (row.humanFeedback === 'UNRATED' ? 'info' : 'warning')">
              {{ feedbackLabel(row.humanFeedback) }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="role === 'JOB_SEEKER'" label="操作" width="115" fixed="right">
          <template #default="{ row }">
            <el-button type="success" size="small" @click="startChatAsSeeker(row)">立即沟通</el-button>
          </template>
        </el-table-column>
        <el-table-column v-if="role === 'ENTERPRISE' || role === 'ADMIN'" label="操作" width="250" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="role === 'ENTERPRISE'"
              :type="isInLibrary(row.resumeId) ? 'info' : 'warning'"
              link
              :disabled="isInLibrary(row.resumeId)"
              @click="addToResumeLibrary(row)"
            >
              {{ isInLibrary(row.resumeId) ? '已入简历库' : '加入简历库' }}
            </el-button>
            <el-button v-if="role === 'ENTERPRISE'" type="success" link @click="startChatAsHr(row)">立即沟通</el-button>
            <el-button type="primary" link @click="openFeedback(row)">反馈校准</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="fbDialog" title="人工反馈与匹配评分校准" width="520px">
      <el-form :model="fbForm" label-width="95px" v-if="currentMatch">
        <el-form-item label="系统原得分">
          <span>综合 {{ currentMatch.totalScore }} 分（规则 {{ currentMatch.ruleScore }} / 语义 {{ currentMatch.semanticScore }}）</span>
        </el-form-item>
        <el-form-item label="完整理由">
          <div style="font-size:13px;color:#334155;line-height:1.6;">{{ currentMatch.explanation }}</div>
        </el-form-item>
        <el-form-item label="反馈结论">
          <el-radio-group v-model="fbForm.humanFeedback">
            <el-radio value="ACCURATE">评分准确</el-radio>
            <el-radio value="OVERESTIMATED">系统高估</el-radio>
            <el-radio value="UNDERESTIMATED">系统低估</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="校准后得分">
          <el-input-number v-model="fbForm.calibratedScore" :min="0" :max="100" :precision="1" />
        </el-form-item>
        <el-form-item label="反馈备注">
          <el-input v-model="fbForm.feedbackComment" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="fbDialog = false">取消</el-button>
        <el-button type="primary" @click="submitFeedback">提交校准</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const role = computed(() => userStore.role)
const jobs = ref([])
const resumes = ref([])
const matches = ref([])
const selectedJobId = ref(null)
const selectedResumeId = ref(null)
const running = ref(false)
const fbDialog = ref(false)
const currentMatch = ref(null)
const fbForm = ref({ humanFeedback: 'ACCURATE', calibratedScore: 85, feedbackComment: '' })
const libraryResumeIds = ref([])

const isInLibrary = (resumeId) => libraryResumeIds.value.includes(Number(resumeId))

const loadLibraryIds = async () => {
  if (role.value !== 'ENTERPRISE') return
  const ids = await http.get('/resumes/library/ids')
  libraryResumeIds.value = (ids || []).map((id) => Number(id))
}

const addToResumeLibrary = async (row) => {
  await http.post('/resumes/library', {
    resumeId: row.resumeId,
    sourceJobId: row.jobId,
    sourceJobTitle: row.jobTitle,
    matchScore: row.calibratedScore ?? row.totalScore
  })
  if (!isInLibrary(row.resumeId)) {
    libraryResumeIds.value.push(Number(row.resumeId))
  }
  ElMessage.success(`已将「${row.candidateName}」加入候选人简历库`)
}

const parseJson = (s) => { try { return JSON.parse(s || '[]') } catch { return [] } }
const feedbackLabel = (f) => ({ UNRATED: '待反馈', ACCURATE: '准确', OVERESTIMATED: '高估', UNDERESTIMATED: '低估' }[f] || f)

const loadInit = async () => {
  if (role.value === 'JOB_SEEKER') {
    resumes.value = await http.get('/resumes')
    if (resumes.value.length) {
      selectedResumeId.value = resumes.value[0].id
      matches.value = await http.get(`/matches/by-resume/${selectedResumeId.value}`)
    }
  } else {
    jobs.value = await http.get('/jobs')
    if (jobs.value.length) selectedJobId.value = jobs.value[0].id
    matches.value = await http.get('/matches/recent')
    await loadLibraryIds()
  }
}

const rankForJob = async () => {
  if (!selectedJobId.value) return
  running.value = true
  try {
    matches.value = await http.post(`/matches/rank-candidates/${selectedJobId.value}`)
    ElMessage.success('候选人匹配打分与排序完成')
  } finally { running.value = false }
}

const recommendForResume = async () => {
  if (!selectedResumeId.value) return
  running.value = true
  try {
    matches.value = await http.post(`/matches/recommend-jobs/${selectedResumeId.value}`)
    ElMessage.success('岗位智能推荐完成')
  } finally { running.value = false }
}

const startChatAsHr = (row) => {
  const myId = userStore.userInfo?.userId
  if (!row.candidateUserId || Number(row.candidateUserId) === Number(myId)) {
    ElMessage.warning('该候选人简历由企业本地批量导入，尚未绑定求职者站内账号，暂无法发起站内直聊')
    return
  }
  router.push({
    path: '/direct-chat',
    query: { peerUserId: row.candidateUserId, jobId: row.jobId, resumeId: row.resumeId }
  })
}

const startChatAsSeeker = (row) => {
  if (!row.publisherId) {
    ElMessage.warning('该岗位暂未关联招聘 HR 账号')
    return
  }
  router.push({
    path: '/direct-chat',
    query: { peerUserId: row.publisherId, jobId: row.jobId, resumeId: row.resumeId }
  })
}

const openFeedback = (row) => {
  currentMatch.value = row
  fbForm.value = {
    humanFeedback: row.humanFeedback === 'UNRATED' ? 'ACCURATE' : row.humanFeedback,
    calibratedScore: Number(row.calibratedScore ?? row.totalScore),
    feedbackComment: row.feedbackComment || ''
  }
  fbDialog.value = true
}

const submitFeedback = async () => {
  await http.post(`/matches/${currentMatch.value.id}/feedback`, fbForm.value)
  ElMessage.success('人工反馈校准已保存')
  fbDialog.value = false
  matches.value = await http.get('/matches/recent')
}

onMounted(loadInit)
</script>
