<template>
  <el-dialog v-model="open" title="人岗匹配人工复核" width="min(680px, 95vw)" align-center
    :close-on-click-modal="false" :close-on-press-escape="!saving" :show-close="!saving"
    @closed="$emit('close')" append-to-body>
    <div class="review">
      <div class="line">
        <strong>{{ record.candidateName || '候选人' }} · 简历 #{{ record.resumeId }}</strong>
        <el-icon><Right /></el-icon>
        <strong>{{ record.jobTitle || '岗位 #' + record.jobId }}</strong>
        <el-tag :type="reviewed ? 'success' : 'info'">{{ reviewed ? '已复核' : '待复核' }}</el-tag>
      </div>
      <el-skeleton v-if="loading" :rows="3" animated />
      <el-alert v-else-if="!resume || !job" type="warning" :closable="false" title="简历或岗位资料不可用，暂不能提交复核" />
      <template v-else>
        <table>
          <thead><tr><th>核对项</th><th>简历资料</th><th>岗位要求</th></tr></thead>
          <tbody>
            <tr><th>学历</th><td>{{ resume.highestEducation || '未填写' }}</td><td>{{ job.minEducation || '不限' }}</td></tr>
            <tr><th>经验</th><td>{{ resume.workYears == null ? '未填写' : resume.workYears + ' 年' }}</td>
              <td>{{ job.minWorkYears ? job.minWorkYears + ' 年以上' : '不限' }}</td></tr>
            <tr><th>技能</th><td>{{ tags(resume.skillsJson) }}</td><td>{{ tags(job.requiredSkillsJson) }}
              <div v-if="list(job.bonusSkillsJson).length">加分项 · {{ tags(job.bonusSkillsJson) }}</div></td></tr>
          </tbody>
        </table>
        <details>
          <summary>查看岗位职责与项目经历</summary>
          <p>{{ job.responsibilities || '未提供岗位职责' }}</p>
          <p>{{ job.requirements || '未提供任职要求' }}</p>
          <p v-for="(item,i) in projects" :key="i">{{ item }}</p>
          <p v-if="!projects.length">简历未提供结构化项目经历</p>
        </details>
      </template>
      <section>
        <div class="line"><strong>系统原分　{{ record.totalScore }}</strong>
          <span>规则分 {{ record.ruleScore }}　语义分 {{ record.semanticScore }}</span></div>
        <p>{{ record.explanation || '暂无系统评分说明' }}</p>
      </section>
      <div v-if="reviewed" class="prior">上次复核　{{ record.calibratedScore ?? '未评分' }} 分 · {{ labels[record.humanFeedback] }}
        <p v-if="record.feedbackComment">{{ record.feedbackComment }}</p>
      </div>
      <div class="line">
        <strong>人工评分</strong>
        <el-input-number v-model="value" :min="0" :max="100" :precision="2" :step="1"
          :disabled="saving" controls-position="right" placeholder="0–100 分" aria-label="人工评分" />
        <el-button :disabled="saving" @click="value = original">认可原分</el-button>
        <el-tag v-if="decision" :type="difference ? 'warning' : 'success'">
          {{ labels[decision] }}{{ difference ? ' · ' + (difference > 0 ? '+' : '') + difference + ' 分' : '' }}
        </el-tag>
      </div>
      <el-input v-model="comment" type="textarea" :rows="2" :maxlength="512" show-word-limit :disabled="saving"
        aria-label="复核意见" :placeholder="difference ? '请说明调整分数的依据，如项目经历与岗位要求的差异' : '复核意见（调整分数时必填）'" />
    </div>
    <template #footer>
      <el-button :disabled="saving" @click="open = false">取消</el-button>
      <el-button type="primary" :loading="saving" :disabled="!valid" @click="submit">提交复核</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'

const { record } = defineProps({ record: { type:Object, required:true } })
const emit = defineEmits(['close','saved'])
const open = ref(true)
const loading = ref(true)
const saving = ref(false)
const resume = ref(null)
const job = ref(null)
const labels = { ACCURATE:'原分合理', OVERESTIMATED:'原分偏高', UNDERESTIMATED:'原分偏低' }
const reviewed = !!labels[record.humanFeedback]
const original = Number(record.totalScore)
const value = ref(reviewed && record.calibratedScore != null ? Number(record.calibratedScore) : undefined)
const comment = ref(record.feedbackComment || '')
const difference = computed(() => Number.isFinite(value.value) ? Number((value.value - original).toFixed(2)) : null)
const decision = computed(() => difference.value == null ? '' : difference.value === 0 ? 'ACCURATE'
  : difference.value > 0 ? 'UNDERESTIMATED' : 'OVERESTIMATED')
const valid = computed(() => !loading.value && job.value && resume.value && !!decision.value &&
  (!difference.value || !!comment.value.trim()))
function list(raw) {
  try {
    const arr = typeof raw === 'string' ? JSON.parse(raw) : raw
    return Array.isArray(arr) ? arr : []
  } catch { return [] }
}
const tags = raw => list(raw).join('、') || '未列明'
const projects = computed(() => list(resume.value?.projectExperienceJson).map(item =>
  typeof item === 'string' ? item : Object.values(item || {}).filter(Boolean).join(' · ')).filter(Boolean))
onMounted(async () => {
  try {
    [resume.value, job.value] = await Promise.all([http.get('/resumes/' + record.resumeId), http.get('/jobs/' + record.jobId)])
  } catch { /* 请求错误由统一拦截器提示 */ }
  finally { loading.value = false }
})
async function submit() {
  if (!valid.value || saving.value) return
  saving.value = true
  try {
    await http.post('/matches/' + record.id + '/feedback', {
      humanFeedback:decision.value, calibratedScore:value.value, feedbackComment:comment.value.trim()
    })
    ElMessage.success('复核结果已保存')
    open.value = false
    emit('saved')
  } finally { saving.value = false }
}
</script>

<style scoped>
.review { max-height:calc(100dvh - 165px); overflow:auto; padding:2px 8px; color:#334155; line-height:1.55; overflow-wrap:anywhere; }
.line { display:flex; align-items:center; flex-wrap:wrap; gap:10px; }
.line > .el-tag { margin-left:auto; }
strong { color:#173655; font-size:15px; }
table { width:100%; border-collapse:collapse; margin:12px 0 6px; table-layout:fixed; }
th,td { padding:7px 10px; text-align:left; border:1px solid #e1e8ef; }
th { background:#f5f7fa; font-weight:500; }
th:first-child { width:74px; }
summary { cursor:pointer; color:#1266b3; }
p { margin:4px 0 0; white-space:pre-wrap; }
section,.prior { padding:11px 14px; background:#f0f6ff; margin:12px 0; border-radius:6px; }
.prior { background:#f5f7fa; }
section span { color:#54708e; font-size:13px; }
.el-textarea { margin-top:12px; }
</style>
