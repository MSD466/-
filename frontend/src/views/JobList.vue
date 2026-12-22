<template>
  <div>
    <el-card style="margin-bottom:16px;">
      <div style="display:flex;gap:10px;flex-wrap:wrap;align-items:center;">
        <el-input v-model="query.keyword" placeholder="搜索岗位名称/职责/企业" style="width:220px;" clearable />
        <el-input v-model="query.city" placeholder="城市（如桂林）" style="width:130px;" clearable />
        <el-select v-model="query.minEducation" placeholder="最低学历" clearable style="width:120px;">
          <el-option v-for="e in ['大专','本科','硕士','博士']" :key="e" :label="e" :value="e" />
        </el-select>
        <el-input v-model="query.skill" placeholder="必备技能（如Spring Boot）" style="width:180px;" clearable />
        <el-button type="primary" @click="loadJobs">多条件检索</el-button>
        <el-button v-if="role === 'ENTERPRISE'" type="success" @click="jobDialog = true">发布新岗位画像</el-button>
        <el-button v-if="role === 'ENTERPRISE' || role === 'ADMIN'" type="info" plain @click="openSkillDrawer">
          技能标签体系维护
        </el-button>
      </div>
      <div v-if="seeker" class="match-tools">
        <template v-if="myResumes.length">
          <el-select v-model="resumeId" aria-label="匹配简历" style="width:205px" @change="fetchScores()">
            <el-option v-for="r in myResumes" :key="r.id" :value="r.id" :label="r.fileName" />
          </el-select>
          <el-button type="primary" :plain="order !== 2" :aria-pressed="order === 2"
            :loading="loadingScores" @click="toggleRecommended">{{ order === 2 ? '✓ 推荐优先' : '推荐优先' }}</el-button>
          <el-button link type="primary" :disabled="loadingScores" @click="fetchScores(true)">AI 评估</el-button>
          <el-select v-model="minimum" style="width:140px" aria-label="最低匹配分">
            <el-option label="技能匹配不限" :value="0" />
            <el-option v-for="n in [60,70,80,90]" :key="n" :label="n + ' 分及以上'" :value="n" />
          </el-select>
          <el-select v-if="gaps.length" v-model="gap" clearable placeholder="待补技能" style="width:155px">
            <el-option v-for="[name,count] in gaps" :key="name" :label="name+' · '+count+' 条'" :value="name"/>
          </el-select>
        </template>
        <el-button v-else link type="primary" @click="router.push('/resumes')">上传简历，获取岗位推荐</el-button>
      </div>
    </el-card>

    <el-card>
      <div v-if="seeker && resumeId" class="notice">
        {{ order === 2 ? '按预计初筛通过率从高到低排列。' : '' }}技能匹配仅看技能重合度。初筛估算另计学历、年限和 AI 经历评估，仅供参考，非历史录取率。
      </div>
      <CompareBar v-if="role === 'JOB_SEEKER'" title="岗位对比" :selected="selectedJobs"
        :count="visibleJobs.length" :fields="jobFields" :heading="row => row.title"
        @clear="jobTable.clearSelection()">
        <el-switch v-model="savedOnly" active-text="只看收藏" />
        <el-select v-model="salaryFloor" style="width:124px" aria-label="起薪筛选">
          <el-option label="起薪不限" :value="0" />
          <el-option v-for="n in [5, 8, 10, 12, 15, 20]" :key="n" :label="'起薪 ≥ ' + n + 'K'" :value="n" />
        </el-select>
        <el-button text @click="resetFilters">重置筛选</el-button>
        <template #afterCompare>
          <el-button type="primary" :disabled="!selectedJobs.length || busy" @click="openApply(selectedJobs)">
            一键投递{{ selectedJobs.length ? '（' + selectedJobs.length + '）' : '' }}
          </el-button>
        </template>
        <template #action="{ row }">
          <el-button link type="primary" @click="toggleSaved(row.id)">{{ saved.has(row.id) ? '取消收藏' : '收藏' }}</el-button>
        </template>
      </CompareBar>
      <el-table ref="jobTable" row-key="id" :data="visibleJobs" stripe border @selection-change="selectedJobs = $event">
        <el-table-column v-if="role === 'JOB_SEEKER'" type="selection" fixed="left" width="44" />
        <el-table-column v-if="role !== 'JOB_SEEKER'" prop="id" label="ID" width="60" />
        <el-table-column prop="title" label="岗位名称" min-width="190">
          <template #header>
            岗位名称
            <el-button v-if="seeker" link type="primary" :disabled="!resumeId"
              @click="order = order === -1 ? 1 : -1">技能匹配 {{ order === -1 ? '↓' : order === 1 ? '↑' : '↕' }}</el-button>
          </template>
          <template #default="{ row }">
            <el-tooltip v-if="seeker" placement="top" :show-after="180">
              <template #content>
                <div v-if="resumeId" style="max-width:330px;line-height:1.8">
                  <strong>技能匹配 {{ percent(score(row)) }} · 预计初筛通过率 {{ percent(fit(row).chance) }}</strong><br>
                  已匹配　{{ fit(row).hit.join('、') || '无' }}<br>
                  待补技能　{{ missing(row).join('、') || '无' }}<br>
                  {{ basis(row) }}
                </div>
                <span v-else>上传简历后可查看匹配度</span>
              </template>
              <el-link type="primary" @click="showJob(row)">{{ row.title }}</el-link>
            </el-tooltip>
            <span v-else>{{ row.title }}</span>
            <div v-if="seeker && compact">
              <el-link @click="showCompany(row)">{{ row.companyName }}</el-link>
              · {{ row.city }} · {{ row.salaryMin }}–{{ row.salaryMax }}K
              <el-tag v-if="row.aiRiskLevel === 'HIGH'" type="danger">高风险</el-tag>
            </div>
            <div v-if="seeker && resumeId" style="font-size:12px;color:#526780">
              技能 {{ percent(score(row)) }} · 初筛 {{ percent(fit(row).chance) }} {{ fit(row).ai ? 'AI' : '规则' }}
            </div>
          </template>
        </el-table-column>
        <el-table-column v-if="!compact || !seeker" prop="companyName" label="所属企业" min-width="140">
          <template #default="{ row }">
            <el-link v-if="seeker && row.companyName" @click="showCompany(row)">{{ row.companyName }}</el-link>
            <span v-else>{{ row.companyName }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="!compact || !seeker" prop="city" label="城市" width="80" />
        <el-table-column v-if="!compact || !seeker" label="薪资(K)" width="95">
          <template #default="{ row }">{{ row.salaryMin }}-{{ row.salaryMax }}K</template>
        </el-table-column>
        <el-table-column v-if="!compact || !seeker" prop="minEducation" label="学历" width="75" />
        <el-table-column v-if="!compact || !seeker" prop="minWorkYears" label="年限" width="75" />
        <el-table-column v-if="!compact || !seeker" label="必备技能" min-width="190">
          <template #default="{ row }">
            <el-tag v-for="s in parseJson(row.requiredSkillsJson)" :key="s" size="small" type="primary" style="margin:2px;">{{ s }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="!compact || !seeker" label="AI虚假招聘预检" width="130">
          <template #default="{ row }">
            <el-tooltip :content="row.aiRiskReason || '无风险说明'">
              <el-tag :type="row.aiRiskLevel === 'HIGH' ? 'danger' : (row.aiRiskLevel === 'MEDIUM' ? 'warning' : 'success')">
                {{ row.aiRiskLevel }} ({{ row.aiRiskScore }})
              </el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column v-if="role === 'ADMIN'" prop="auditStatus" label="审核状态" width="100" />
        <el-table-column v-if="role === 'JOB_SEEKER'" label="操作" :width="compact ? 218 : 245" :fixed="compact ? false : 'right'">
          <template #default="{ row }">
            <el-button link :type="saved.has(row.id) ? 'warning' : 'primary'" @click="toggleSaved(row.id)">
              {{ saved.has(row.id) ? '★ 已收藏' : '☆ 收藏' }}
            </el-button>
            <el-button type="success" size="small" @click="startDirectChat(row)">立即沟通</el-button>
            <el-button type="primary" size="small"  :disabled="busy" @click="openApply([row])">投递</el-button>
          </template>
        </el-table-column>
        <el-table-column v-if="role === 'ENTERPRISE'" label="招聘操作" width="185" fixed="right">
          <template #default="{ row }">
            <template v-if="ownsJob(row)">
              <el-button link type="primary"
              @click="router.push({ path: '/matches', query: { jobId: row.id } })">匹配候选人</el-button>
              <el-button type="danger" link :loading="deleting.has(row.id)" @click="deleteJob(row)">删除</el-button>
            </template>
          </template>
        </el-table-column>
        <el-table-column v-if="role === 'ADMIN'" label="监管操作" width="130" fixed="right">
          <template #default="{ row }">
            <el-button type="success" link @click="auditJob(row.id, 'APPROVED')">通过</el-button>
            <el-button type="danger" link @click="auditJob(row.id, 'REJECTED')">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <CompanyDetails v-if="company" :company="company" @closed="company = null" @select="showJob" />
    <JobDetails v-if="detail" v-model="detailOpen" :job="detail" :resume="currentResume"
      :fit="fit(detail)" :explanation="match(detail)?.explanation" :saved="saved.has(detail.id)"
      :busy="busy" @save="toggleSaved(detail.id)" @apply="detailOpen=false; openApply([detail])" />
    <el-dialog append-to-body v-model="applyDialog" title="确认投递岗位" width="min(510px, 94vw)"
      :show-close="!busy" :close-on-click-modal="!busy" :close-on-press-escape="!busy">
      <el-select v-model="selectedResumeId" :disabled="busy" @change="failedIds.clear()" placeholder="请选择要投递的个人简历" style="width:100%;">
        <el-option v-for="r in myResumes" :key="r.id" :label="`${r.candidateName} - ${r.fileName}`" :value="r.id" />
      </el-select>
      <p>共 {{ targets.length }} 个岗位，待投递 {{ pending.length }} 个</p>
      <div style="max-height:32vh;overflow:auto">
        <div v-for="job in targets" :key="job.id" style="display:flex;justify-content:space-between;padding:8px 0">
          <span>{{ job.title }} · {{ job.companyName }}</span>
          <el-tag v-if="alreadySent(job)" type="success">已投递</el-tag>
          <el-tag v-else-if="failedIds.has(job.id)" type="danger">未成功</el-tag>
        </div>
      </div>
      <template #footer>
        <el-button :disabled="busy" @click="applyDialog = false">{{ pending.length ? '取消' : '关闭' }}</el-button>
        <el-button type="primary" :loading="busy" :disabled="!pending.length || !selectedResumeId" @click="confirmApply">
          {{ failedIds.size ? '重试未成功岗位' : '确认投递' }}（{{ pending.length }}）
        </el-button>
      </template>
    </el-dialog>

    <!-- 企业发布岗位画像弹窗 -->
    <el-dialog v-model="jobDialog" title="发布岗位画像（自动触发AI虚假招聘风险预检）" width="620px">
      <el-form :model="jobForm" label-width="95px">
        <el-form-item label="岗位名称"><el-input v-model="jobForm.title" /></el-form-item>
        <el-row :gutter="10">
          <el-col :span="12"><el-form-item label="城市"><el-input v-model="jobForm.city" /></el-form-item></el-col>
          <el-col :span="12"><el-form-item label="最低学历">
            <el-select v-model="jobForm.minEducation" style="width:100%;">
              <el-option v-for="e in ['大专','本科','硕士','博士']" :key="e" :label="e" :value="e" />
            </el-select>
          </el-form-item></el-col>
          <el-col :span="8"><el-form-item label="最低月薪K"><el-input-number v-model="jobForm.salaryMin" :min="1" style="width:100%;" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="最高月薪K"><el-input-number v-model="jobForm.salaryMax" :min="1" style="width:100%;" /></el-form-item></el-col>
          <el-col :span="8"><el-form-item label="最低年限"><el-input-number v-model="jobForm.minWorkYears" :min="0" :step="0.5" style="width:100%;" /></el-form-item></el-col>
        </el-row>
        <el-form-item label="必备技能">
          <el-select v-model="jobForm.requiredSkills" multiple filterable allow-create style="width:100%;">
            <el-option v-for="t in skillTags" :key="t.tagName" :label="t.tagName" :value="t.tagName" />
          </el-select>
        </el-form-item>
        <el-form-item label="加分技能">
          <el-select v-model="jobForm.bonusSkills" multiple filterable allow-create style="width:100%;">
            <el-option v-for="t in skillTags" :key="t.tagName" :label="t.tagName" :value="t.tagName" />
          </el-select>
        </el-form-item>
        <el-form-item label="岗位职责"><el-input v-model="jobForm.responsibilities" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="任职要求"><el-input v-model="jobForm.requirements" type="textarea" :rows="3" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="jobDialog = false">取消</el-button>
        <el-button type="primary" @click="submitJob">提交发布并AI预检</el-button>
      </template>
    </el-dialog>

    <!-- 技能标签体系维护抽屉（仅企业与管理员可见） -->
    <el-drawer v-model="skillDrawer" title="技能标签与同义词体系维护" size="52%">
      <div style="display:flex;gap:8px;margin-bottom:14px;">
        <el-input v-model="newSkill.tagName" placeholder="标准技能名" style="width:140px;" />
        <el-select v-model="newSkill.category" style="width:120px;">
          <el-option v-for="c in ['LANGUAGE','FRAMEWORK','DATABASE','AI','DEVOPS','SOFT_SKILL']" :key="c" :label="c" :value="c" />
        </el-select>
        <el-input v-model="newSkill.synonymsJson" placeholder='同义词JSON 如 ["K8s"]' style="flex:1;" />
        <el-button type="primary" @click="addSkill">新增</el-button>
      </div>
      <el-table :data="skillTags" size="small" border>
        <el-table-column prop="tagName" label="标准名称" width="130" />
        <el-table-column prop="category" label="分类" width="110" />
        <el-table-column prop="weight" label="权重" width="70" />
        <el-table-column prop="synonymsJson" label="同义词映射" />
        <el-table-column v-if="role === 'ADMIN'" label="操作" width="70">
          <template #default="{ row }">
            <el-button type="danger" link size="small" @click="deleteSkill(row.id)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-drawer>
  </div>
</template>

<script setup>
import { evaluateJob } from './jobFit'
import CompanyDetails from '../components/CompanyDetails.vue'
import JobDetails from '../components/JobDetails.vue'
import CompareBar from '../components/CompareBar.vue'
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const role = computed(() => userStore.role)
const jobs = ref([])
const skillTags = ref([])
const myResumes = ref([])
const query = ref({ keyword: '', city: '', minEducation: '', skill: '' })
const jobDialog = ref(false)
const skillDrawer = ref(false)
const applyDialog = ref(false)
const targets = ref([])
const historyRows = ref([])
const failedIds = ref(new Set())
const busy = ref(false)
const selectedResumeId = ref(null)

const jobForm = ref({
  title: '', city: '桂林', salaryMin: 10, salaryMax: 16, minEducation: '本科', minWorkYears: 1,
  requiredSkills: ['Java', 'Spring Boot'], bonusSkills: ['Vue 3'], responsibilities: '', requirements: ''
})
const newSkill = ref({ tagName: '', category: 'FRAMEWORK', synonymsJson: '[]', weight: 1.0 })

const parseJson = (s) => { try { return JSON.parse(s || '[]') } catch { return [] } }
const loadJobs = async () => { jobs.value = await http.get('/jobs', { params: query.value }) }
const selectedJobs = ref([])
const jobTable = ref()
const savedOnly = ref(false)
const salaryFloor = ref(0)
const savedKey = 'savedJobs:' + userStore.userInfo?.userId
const saved = ref(new Set())
if (role.value === 'JOB_SEEKER') {
  try {
    const ids = JSON.parse(localStorage.getItem(savedKey))
    if (Array.isArray(ids)) saved.value = new Set(ids)
  } catch { ElMessage.warning('无法读取本机收藏') }
}
function toggleSaved(id) {
  const next = new Set(saved.value)
  if (next.has(id)) next.delete(id)
  else next.add(id)
  try {
    localStorage.setItem(savedKey, JSON.stringify([...next]))
    saved.value = next
  } catch { ElMessage.error('浏览器无法保存收藏') }
}
const compactQuery = window.matchMedia('(max-width: 900px)')
const compact = ref(compactQuery.matches)
const resize = event => { compact.value = event.matches }
onMounted(() => compactQuery.addEventListener('change', resize))
onUnmounted(() => compactQuery.removeEventListener('change', resize))
const route = useRoute()
const seeker = computed(() => role.value === 'JOB_SEEKER')
const resumeId = ref(null)
const scores = ref(new Map())
const loadingScores = ref(false)
const order = ref(route.query.sort === 'match' ? 2 : 0)
const minimum = ref(0)
const gap = ref('')
const detail = ref(null)
const company = ref(null)
const detailOpen = ref(false)
const match = job => scores.value.get(job.id)
const currentResume = computed(() => myResumes.value.find(r => r.id === resumeId.value))
const results = computed(() => new Map(jobs.value.map(j => [j.id, evaluateJob(j, currentResume.value, match(j))])))
const fit = job => results.value.get(job.id) ?? evaluateJob(job, currentResume.value, match(job))
const score = job => fit(job).skill
const percent = n => n == null ? '暂无' : n + '%'
const basis = job => [fit(job).ai ? 'AI 辅助估算' : '规则估算', ...(fit(job).reasons || [])].join(' · ')
const missing = job => fit(job).missing || []
let version = 0
async function fetchScores(refresh = false) {
  if (!resumeId.value) return
  const current = ++version
  loadingScores.value = true
  if (!refresh) {
    scores.value = new Map()
    gap.value = ''
    minimum.value = 0
  }
  try {
    const rows = refresh
      ? await http.post('/matches/recommend-jobs/' + resumeId.value)
      : await http.get('/matches/by-resume/' + resumeId.value)
    if (current !== version) return
    scores.value = new Map(rows.map(row => [row.jobId, row]))
    if (refresh) {
      order.value = 2
      if (!rows.some(row => evaluateJob({}, currentResume.value, row).ai)) ElMessage.info('未取得 AI 评估，当前按规则估算')
    }
  } finally {
    if (current === version) loadingScores.value = false
  }
}
async function loadRecommendations() {
  myResumes.value = await http.get('/resumes')
  resumeId.value = myResumes.value.find(r => String(r.id) === route.query.resumeId)?.id ?? myResumes.value[0]?.id
  await fetchScores()
}
function toggleRecommended() {
  order.value = order.value === 2 ? 0 : 2
  if (order.value === 2 && ![...results.value.values()].some(r => r.ai)) return fetchScores(true)
}
const eligible = computed(() => jobs.value.filter(job =>
  (!savedOnly.value || saved.value.has(job.id)) &&
  (!salaryFloor.value || Number(job.salaryMin) >= salaryFloor.value) &&
  (!minimum.value || score(job) >= minimum.value)))
const gaps = computed(() => {
  const counts = new Map()
  for (const job of eligible.value) {
    for (const name of new Set(missing(job))) counts.set(name, (counts.get(name) || 0) + 1)
  }
  return [...counts].sort((a,b) => b[1] - a[1]).slice(0,6)
})
watch(gaps, list => {
  if (!list.some(([name]) => name === gap.value)) gap.value = ''
})
const visibleJobs = computed(() => {
  const rows = eligible.value.filter(job => !gap.value || missing(job).includes(gap.value))
  if (order.value) rows.sort((a,b) => {
    const value = order.value === 2 ? job => fit(job).chance : score
    const left = value(a), right = value(b)
    if (left == null || right == null) return Number(left == null) - Number(right == null)
    if (order.value === 2) return right - left || (score(b) ?? -1) - (score(a) ?? -1)
    return (left - right) * order.value
  })
  return rows
})
function showJob(job) {
  detail.value = job
  detailOpen.value = true
}
function showCompany(job) {
  company.value = job
}
function resetFilters() {
  order.value = 0
  minimum.value = 0
  gap.value = ''
  savedOnly.value = false
  salaryFloor.value = 0
  query.value = { keyword: '', city: '', minEducation: '', skill: '' }
  return loadJobs()
}
const jobFields = [
  ['技能匹配', j => percent(score(j))], ['预计初筛通过率', j => percent(fit(j).chance)],
  ['估算依据', basis], ['待补技能', j => missing(j).join('、') || '无'],
  ['推荐理由', j => match(j)?.explanation],
  ['企业', j => j.companyName], ['城市', j => j.city],
  ['月薪', j => j.salaryMin != null && j.salaryMax != null ? j.salaryMin + '–' + j.salaryMax + 'K' : '面议'],
  ['学历', j => j.minEducation], ['经验', j => j.minWorkYears ? j.minWorkYears + ' 年' : '不限'],
  ['必备技能', j => parseJson(j.requiredSkillsJson)?.join('、') || '—'],
  ['加分技能', j => parseJson(j.bonusSkillsJson)?.join('、') || '—'],
  ['工作职责', j => j.responsibilities], ['任职要求', j => j.requirements]
]
const loadSkills = async () => { skillTags.value = await http.get('/skills') }
const openSkillDrawer = () => { skillDrawer.value = true; loadSkills() }

const startDirectChat = (job) => {
  if (!job.publisherId) {
    ElMessage.warning('该岗位暂未关联招聘 HR 账号')
    return
  }
  router.push({
    path: '/direct-chat',
    query: { peerUserId: job.publisherId, jobId: job.id }
  })
}

const sentIds = computed(() => new Set(historyRows.value
  .filter(item => item.resumeId === selectedResumeId.value).map(item => item.jobId)))
const alreadySent = job => sentIds.value.has(job.id)
const pending = computed(() => targets.value.filter(job => !alreadySent(job)))

async function openApply(rows) {
  if (busy.value || !rows.length) return
  busy.value = true
  targets.value = [...rows]
  failedIds.value.clear()
  try {
    const [resumes, history] = await Promise.all([http.get('/resumes'), http.get('/applications')])
    if (!resumes.length) return ElMessage.warning('请先在“我的简历”中上传简历')
    myResumes.value = resumes
    historyRows.value = history
    selectedResumeId.value = resumes.find(r => r.id === resumeId.value)?.id ?? resumes[0].id
    applyDialog.value = true
  } finally {
    busy.value = false
  }
}

async function confirmApply() {
  if (busy.value || !selectedResumeId.value || !pending.value.length) return
  busy.value = true
  const resumeId = selectedResumeId.value
  const batch = pending.value
  failedIds.value.clear()
  try {
    for (const job of batch) {
      const item = { jobId: job.id, resumeId }
      try {
        await http.post('/applications', item)
      } catch {
        failedIds.value.add(job.id)
        continue
      }
      historyRows.value.push(item)
      jobTable.value?.toggleRowSelection(job, false)
    }
    if (failedIds.value.size) {
      ElMessage.warning('成功 ' + (batch.length - failedIds.value.size) + ' 个，未成功 ' + failedIds.value.size + ' 个')
      return
    }
    ElMessage.success('已投递 ' + batch.length + ' 个岗位，可在“投递与面试”查看进度')
    applyDialog.value = false
  } finally {
    busy.value = false
  }
}

const deleting = ref(new Set())
const ownsJob = job => job.publisherId != null && Number(job.publisherId) === Number(userStore.userInfo?.userId)
async function deleteJob(job) {
  if (!ownsJob(job) || deleting.value.has(job.id)) return
  deleting.value.add(job.id)
  try {
    const confirmed = await ElMessageBox.confirm(
      '删除「' + job.title + '」后，该岗位将从列表移除并停止接收投递。已有投递和面试记录会保留。',
      '删除岗位', { type:'warning', confirmButtonText:'确认删除', cancelButtonText:'取消', confirmButtonClass:'el-button--danger' }
    ).catch(() => false)
    if (!confirmed) return
    await http.delete('/jobs/' + job.id)
    jobs.value = jobs.value.filter(item => item.id !== job.id)
    ElMessage.success('岗位已删除')
  } finally {
    deleting.value.delete(job.id)
  }
}

const submitJob = async () => {
  await http.post('/jobs', {
    ...jobForm.value,
    requiredSkillsJson: JSON.stringify(jobForm.value.requiredSkills),
    bonusSkillsJson: JSON.stringify(jobForm.value.bonusSkills)
  })
  ElMessage.success('岗位发布成功')
  jobDialog.value = false
  await loadJobs()
}

const auditJob = async (id, auditStatus) => {
  await http.post(`/jobs/${id}/audit`, { auditStatus })
  ElMessage.success('岗位审核状态已更新')
  await loadJobs()
}

const addSkill = async () => {
  await http.post('/skills', newSkill.value)
  ElMessage.success('技能标签已添加')
  newSkill.value.tagName = ''
  await loadSkills()
}

const deleteSkill = async (id) => {
  await http.delete(`/skills/${id}`)
  ElMessage.success('已删除技能标签')
  await loadSkills()
}

onMounted(() => {
  loadJobs()
  if (seeker.value) loadRecommendations()
  else loadSkills()
})
</script>
<style scoped>
.notice { color:#526780;font-size:13px;margin-bottom:14px;line-height:1.6; }
.match-tools { display:flex; align-items:center; gap:12px; flex-wrap:wrap; margin-top:14px; }
.match-tools .el-button { margin:0; }
</style>
