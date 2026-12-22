<template>
  <el-drawer class="job-sheet" v-model="open" title="岗位详情" size="min(610px, 100vw)"
    append-to-body destroy-on-close>
    <template #header="{ titleId }">
      <div class="summary">
        <div class="headline">
          <h2 :id="titleId">{{ job.title }}</h2>
          <strong>{{ job.salaryMin != null && job.salaryMax != null ? job.salaryMin + '–' + job.salaryMax + 'K' : '薪资面议' }}</strong>
        </div>
        <div class="meta">
          <span><el-icon><OfficeBuilding /></el-icon>{{ job.companyName || '企业未填写' }}</span>
          <span><el-icon><Location /></el-icon>{{ job.city || '地点不限' }}</span>
          <span><el-icon><School /></el-icon>{{ job.minEducation || '学历不限' }}</span>
          <span><el-icon><Suitcase /></el-icon>{{ job.minWorkYears ? job.minWorkYears + ' 年以上' : '经验不限' }}</span>
        </div>
      </div>
    </template>
    <section v-if="resume">
      <div class="line">
        <h3><el-icon><DataAnalysis /></el-icon>匹配分析</h3>
        <span class="filename" :title="resume.fileName">{{ resume.fileName }}</span>
      </div>
      <div class="metrics">
        <div v-for="m in metrics" :key="m.label">
          <div class="line"><span>{{ m.label }}</span><b :style="{color:m.color}">{{ m.value == null ? '暂无' : m.value + '%' }}</b></div>
          <el-progress :percentage="m.value ?? 0" :show-text="false" :stroke-width="6" :color="m.color" />
        </div>
      </div>
      <div v-for="group in groups" :key="group.label" class="skills">
        <span>{{ group.label }}</span>
        <div>
          <el-tag v-for="name in group.names" :key="name" :type="group.type" effect="light" :disable-transitions="true">{{ name }}</el-tag>
          <small v-if="!group.names.length">{{ group.empty }}</small>
        </div>
      </div>
      <div class="analysis">
        <div class="line">
          <strong>{{ fit.ai ? 'AI 辅助估算' : '规则估算' }}</strong>
          <span>初筛估算仅供参考</span>
        </div>
        <p v-for="reason in fit.reasons" :key="reason">{{ reason }}</p>
        <details v-if="explanation"><summary>查看推荐理由</summary><p>{{ explanation }}</p></details>
      </div>
    </section>
    <section>
      <div class="line">
        <h3><el-icon><Document /></el-icon>岗位信息</h3>
        <el-tag :type="risk.type" size="small">风险预检 · {{ risk.label }}</el-tag>
      </div>
      <p v-if="job.aiRiskReason" class="risk">{{ job.aiRiskReason }}</p>
      <h4>岗位职责</h4>
      <p>{{ job.responsibilities || '暂未填写' }}</p>
      <h4>任职要求</h4>
      <p>{{ job.requirements || '暂未填写' }}</p>
      <div class="requirements">
        <div v-for="row in requirements" :key="row.label" class="skills">
          <span>{{ row.label }}</span>
          <div><el-tag v-for="name in row.names" :key="name" effect="plain">{{ name }}</el-tag>
            <small v-if="!row.names.length">未列明</small>
          </div>
        </div>
      </div>
    </section>
    <template #footer>
      <div class="actions">
        <el-button :type="saved ? 'warning' : 'default'" :icon="saved ? 'StarFilled' : 'Star'"
          :aria-pressed="saved" @click="$emit('save')">{{ saved ? '已收藏' : '收藏岗位' }}</el-button>
        <el-button type="primary" :disabled="busy" icon="Promotion" @click="$emit('apply')">投递简历</el-button>
      </div>
    </template>
  </el-drawer>
</template>

<script setup>
import { computed } from 'vue'
const open = defineModel({ type: Boolean })
const props = defineProps({ job:Object, resume:Object, fit:Object, explanation:String, saved:Boolean, busy:Boolean })
defineEmits(['save','apply'])
const metrics = computed(() => [
  { label:'技能匹配', value:props.fit.skill, color:'#1677d2' },
  { label:'预计初筛通过率', value:props.fit.chance, color:'#078574' }
])
function list(value) {
  try {
    const tags = typeof value === 'string' ? JSON.parse(value) : value
    return Array.isArray(tags) ? tags.map(String) : []
  } catch { return [] }
}
const requirements = computed(() => [
  { label:'必备技能', names:list(props.job.requiredSkillsJson) },
  { label:'加分技能', names:list(props.job.bonusSkillsJson) }
])
const groups = computed(() => {
  const names = requirements.value.flatMap(r => r.names)
  const original = s => names.find(name => name.trim().toLowerCase() === s) || s
  return [
    { label:'已匹配', names:props.fit.hit.map(original), type:'success', empty:'暂无命中技能' },
    { label:'待补充', names:props.fit.missing.map(original), type:'warning', empty:'暂无缺失技能' }
  ]
})
const risk = computed(() => ({
  LOW:{ label:'低风险', type:'success' }, MEDIUM:{ label:'中风险', type:'warning' },
  HIGH:{ label:'高风险', type:'danger' }
}[props.job.aiRiskLevel] || { label:'待评估', type:'info' }))
</script>

<style src="./detailSheet.css"></style>
<style scoped>
.summary { min-width:0; }
.headline,.line,.meta,.meta span,h3,.skills,.actions { display:flex; align-items:center; gap:8px; }
.headline,.line { justify-content:space-between; }
.headline { flex-wrap:wrap; }
h2,h3,h4,p { margin:0; }
h2 { font-size:21px; overflow-wrap:anywhere; }
.headline strong { color:#1677d2; font-size:21px; white-space:nowrap; }
.meta { flex-wrap:wrap; gap:6px 16px; margin-top:12px; font-size:13px; color:#52647b; }
.meta span { gap:5px; }
h3 { font-size:16px; }
h3 .el-icon { color:var(--el-color-primary); font-size:19px; }
.filename { max-width:52%; overflow:hidden; text-overflow:ellipsis; white-space:nowrap; color:#64748b; font-size:13px; }
.metrics { display:grid; grid-template-columns:repeat(2,minmax(0,1fr)); gap:26px; margin:15px 0 18px; }
.metrics .line { margin-bottom:7px; color:#475569; font-size:13px; flex-wrap:wrap; }
.metrics b { font-size:23px; font-variant-numeric:tabular-nums; }
.skills { margin-top:8px; align-items:flex-start; line-height:24px; }
.skills > span { color:#64748b; min-width:62px; font-size:13px; }
.skills > div { display:flex; gap:6px; flex-wrap:wrap; min-width:0; }
.skills small { color:#64748b; }
.analysis { margin-top:15px; background:#f2f7fe; padding:12px 14px; border-radius:6px; font-size:13px; }
.analysis strong,summary { color:#1266b3; }
.analysis span { font-size:12px; color:#64748b; }
summary { cursor:pointer; margin-top:6px; }
h4 { margin-top:15px; font-size:14px; }
p { margin-top:5px; color:#475569; line-height:1.65; white-space:pre-wrap; overflow-wrap:anywhere; }
.risk { font-size:13px; }
.requirements { margin-top:15px; border-top:1px solid #edf1f6; padding-top:6px; }
.actions { justify-content:flex-end; gap:12px; }
.actions .el-button { min-width:120px; height:38px; margin:0; }
.actions .el-button--primary { min-width:158px; }
@media(max-width:480px) {
  .metrics { gap:12px; }
  .metrics .line { flex-direction:column; align-items:flex-start; }
  .actions .el-button { min-width:0; flex:1; }
}
</style>
