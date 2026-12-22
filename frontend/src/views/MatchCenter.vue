<template>
  <div>
    <!-- 企业端专属：按岗位排序候选人 -->
    <el-card v-if="role === 'ENTERPRISE'" style="margin-bottom:16px;">
      <div style="display:flex;gap:12px;flex-wrap:wrap;align-items:center;">
        <el-select :disabled="running" @change="resetFilters(); refreshMatches()" v-model="selectedJobId" placeholder="选择本企业岗位" style="width:280px;">
          <el-option v-for="j in jobs" :key="j.id" :label="`${j.title} (${j.city})`" :value="j.id" />
        </el-select>
        <el-button v-if="selectedJobId" type="primary" :loading="running" @click="rankForJob">按岗位匹配并排序候选人</el-button>
        <el-button v-else @click="router.push('/jobs')">去发布职位</el-button>
      </div>
    </el-card>

    <!-- 求职者专属：按我的简历推荐岗位 -->
    <el-card v-if="role === 'JOB_SEEKER'" style="margin-bottom:16px;">
      <div style="display:flex;gap:12px;flex-wrap:wrap;align-items:center;">
        <el-select :disabled="running" @change="resetFilters(); refreshMatches()" v-model="selectedResumeId" placeholder="选择我的简历" style="width:280px;">
          <el-option v-for="r in resumes" :key="r.id" :label="`${r.candidateName} - ${r.fileName}`" :value="r.id" />
        </el-select>
        <el-button v-if="selectedResumeId" type="success" :loading="running" @click="recommendForResume">为我的简历智能推荐契合岗位</el-button>
        <el-button v-else @click="router.push('/resumes')">去上传简历</el-button>
      </div>
    </el-card>

    <!-- 管理员专属：全局匹配质量监管提示 -->
    <el-alert
      v-if="role === 'ADMIN'"
      title="核对简历与岗位要求，点击「校准」复核系统评分。"
      type="info"
      show-icon
      :closable="false"
      style="margin-bottom:16px;"
    />

    <el-card>
      <CompareBar :title="role === 'ENTERPRISE' ? '候选人对比' : '匹配对比'" :fields="matchFields"
        :selected="selectedRows" :count="filtered.length" :heading="heading" @clear="matchTable.clearSelection()">
        <el-select v-model="threshold" @change="gap = ''" style="width:145px" aria-label="匹配分筛选">
          <el-option label="全部分数" :value="0" />
          <el-option v-for="n in [60,70,80,90]" :key="n" :label="n + ' 分及以上'" :value="n" />
        </el-select>
        <el-select v-if="role !== 'JOB_SEEKER'" v-model="feedback" @change="gap = ''" style="width:135px" aria-label="复核状态" placeholder="全部复核状态">
          <el-option label="全部复核状态" value="" />
          <el-option v-for="f in ['UNRATED','ACCURATE','OVERESTIMATED','UNDERESTIMATED']"
            :key="f" :label="feedbackLabel(f)" :value="f" />
        </el-select>
        <el-button text @click="resetFilters">重置筛选</el-button>
      </CompareBar>
      <div v-if="gaps.length" style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;margin-bottom:16px;font-size:14px">
        {{ role === 'JOB_SEEKER' ? '待补技能' : '常见技能缺口' }}
        <el-check-tag v-for="[skill, count] in gaps" :key="skill" :checked="gap === skill"
          @change="gap = gap === skill ? '' : skill">{{ skill }} · {{ count }} 条</el-check-tag>
      </div>
      <el-table ref="matchTable" :data="filtered" stripe border @selection-change="selectedRows = $event">
        <el-table-column type="selection" fixed="left" width="44" />
        <el-table-column v-if="role !== 'JOB_SEEKER'" prop="candidateName" label="候选人" width="100" />
        <el-table-column prop="jobTitle" label="匹配岗位" width="190" />
        <el-table-column label="综合匹配分" width="120" sortable :sort-by="score" prop="totalScore">
          <template #default="{ row }">
            <el-tag :type="score(row) >= 85 ? 'success' : (score(row) >= 70 ? 'primary' : 'warning')" effect="dark">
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
        <el-table-column v-if="role !== 'JOB_SEEKER'" label="复核结论" width="110">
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
        <el-table-column v-if="role === 'ENTERPRISE' || role === 'ADMIN'" label="操作" :width="role === 'ADMIN' ? 86 : 250" fixed="right">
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
            <el-button type="primary" link @click="currentMatch = row">校准</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <MatchReview v-if="currentMatch" :record="currentMatch" @close="currentMatch = null" @saved="refreshMatches" />
  </div>
</template>

<script setup>
import MatchReview from '../components/MatchReview.vue'
import CompareBar from '../components/CompareBar.vue'
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const role = computed(() => userStore.role)
const jobs = ref([])
const resumes = ref([])
const matches = ref([])
const selectedJobId = ref(null)
const selectedResumeId = ref(null)
const running = ref(false)
const currentMatch = ref(null)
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
const feedbackLabel = (f) => ({ UNRATED: '待复核', ACCURATE: '原分合理', OVERESTIMATED: '原分偏高', UNDERESTIMATED: '原分偏低' }[f] || f)

const threshold = ref(0)
const feedback = ref('')
const gap = ref('')
const matchTable = ref()
const selectedRows = ref([])
const score = r => Number(r.calibratedScore ?? r.totalScore)
const missing = r => [...new Set(parseJson(r.missingSkillsJson) || [])]
const eligible = computed(() => matches.value.filter(r =>
  score(r) >= threshold.value && (!feedback.value || feedback.value === r.humanFeedback)))
const gaps = computed(() => {
  const counts = new Map()
  for (const row of eligible.value) {
    for (const skill of missing(row)) counts.set(skill, (counts.get(skill) || 0) + 1)
  }
  return [...counts].sort((a,b) => b[1] - a[1]).slice(0, 6)
})
const filtered = computed(() => gap.value && gaps.value.some(([name]) => name === gap.value)
  ? eligible.value.filter(r => missing(r).includes(gap.value)) : eligible.value)
function resetFilters() {
  threshold.value = 0
  feedback.value = ''
  gap.value = ''
}
const heading = r => role.value === 'JOB_SEEKER' ? r.jobTitle : r.candidateName + ' · 简历 ' + r.resumeId
const matchFields = [
  ['岗位', r => r.jobTitle], ['综合分', score], ['规则分', r => r.ruleScore],
  ['语义分', r => r.semanticScore], ['已匹配', r => parseJson(r.matchedSkillsJson)?.join('、') || '—'],
  ['待补技能', r => missing(r).join('、') || '无'], ['推荐理由', r => r.explanation]
]
if (role.value !== 'JOB_SEEKER') matchFields.push(['复核结论', r => feedbackLabel(r.humanFeedback)])

let requestId = 0
const refreshMatches = async () => {
  const current = ++requestId
  matches.value = []
  let url = '/matches/recent'
  if (role.value === 'ENTERPRISE') {
    if (!selectedJobId.value) return
    url = `/matches/by-job/${selectedJobId.value}`
  } else if (role.value === 'JOB_SEEKER') {
    if (!selectedResumeId.value) return
    url = `/matches/by-resume/${selectedResumeId.value}`
  }
  const rows = await http.get(url)
  if (current === requestId) matches.value = rows
}

const initialId = (rows, id) => rows.find(row => String(row.id) === id)?.id ?? rows[0]?.id ?? null

const loadInit = async () => {
  if (role.value === 'JOB_SEEKER') {
    resumes.value = await http.get('/resumes')
    selectedResumeId.value = initialId(resumes.value, route.query.resumeId)
  } else if (role.value === 'ENTERPRISE') {
    const rows = await http.get('/jobs')
    jobs.value = rows.filter(job => Number(job.publisherId) === Number(userStore.userInfo?.userId))
    selectedJobId.value = initialId(jobs.value, route.query.jobId)
  }
  await Promise.all([refreshMatches(), loadLibraryIds()])
}

const rankForJob = async () => {
  if (!selectedJobId.value) return
  ++requestId
  running.value = true
  try {
    matches.value = await http.post(`/matches/rank-candidates/${selectedJobId.value}`)
    ElMessage.success('候选人匹配打分与排序完成')
  } finally { running.value = false }
}

const recommendForResume = async () => {
  if (!selectedResumeId.value) return
  ++requestId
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

onMounted(loadInit)
</script>
