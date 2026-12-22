<template>
  <el-drawer v-model="open" class="job-sheet" title="企业详情" size="min(610px, 100vw)"
    append-to-body @closed="$emit('closed')">
    <template #header="{ titleId }">
      <div class="identity">
        <el-icon class="brand"><OfficeBuilding /></el-icon>
        <div>
          <h2 :id="titleId">{{ company.companyName || '企业详情' }}</h2>
          <div class="meta">
            <span v-if="company.companyIndustry"><el-icon><Briefcase /></el-icon>{{ company.companyIndustry }}</span>
            <span v-if="company.companyScale"><el-icon><User /></el-icon>{{ company.companyScale }}</span>
            <span v-if="company.companyCity"><el-icon><Location /></el-icon>{{ company.companyCity }}</span>
          </div>
        </div>
      </div>
    </template>
    <section>
      <h3><el-icon><Document /></el-icon>企业简介</h3>
      <p>{{ company.companyDescription || '该企业暂未填写简介' }}</p>
    </section>
    <section>
      <div class="toolbar">
        <h3><el-icon><Suitcase /></el-icon>在招岗位
          <el-tag v-if="!loading && !failed" size="small" round>{{ visible.length }}</el-tag>
        </h3>
        <el-select v-if="cities.length > 1" v-model="city" placeholder="全部城市" size="small" style="width:112px" aria-label="工作城市">
          <el-option label="全部城市" value="" />
          <el-option v-for="c in cities" :key="c" :label="c" :value="c" />
        </el-select>
      </div>
      <el-skeleton v-if="loading" animated :rows="3" />
      <el-result v-else-if="failed" icon="warning" title="在招岗位加载失败">
        <template #extra><el-button @click="load">重新加载</el-button></template>
      </el-result>
      <el-empty v-else-if="!visible.length" description="暂无在招岗位" :image-size="80" />
      <button v-for="job in visible" :key="job.id" type="button" class="vacancy" @click="$emit('select', job)">
        <span class="position">
          <strong>{{ job.title }}</strong>
          <span class="conditions">{{ [job.city, job.minEducation || '学历不限',
            job.minWorkYears ? job.minWorkYears + ' 年以上' : '经验不限'].filter(Boolean).join('　·　') }}</span>
        </span>
        <b>{{ job.salaryMin != null && job.salaryMax != null ? job.salaryMin + '–' + job.salaryMax + 'K' : '薪资面议' }}</b>
        <el-icon><ArrowRight /></el-icon>
      </button>
    </section>
  </el-drawer>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import http from '../api/http'

const props = defineProps({ company: { type:Object, required:true } })
defineEmits(['closed','select'])
const open = ref(true)
const jobs = ref([])
const loading = ref(true)
const failed = ref(false)
const city = ref('')
const cities = computed(() => [...new Set(jobs.value.map(job => job.city).filter(Boolean))])
const visible = computed(() => jobs.value.filter(job => !city.value || job.city === city.value))
async function load() {
  loading.value = true
  failed.value = false
  try {
    const { enterpriseId, companyName } = props.company
    const rows = await http.get('/jobs', { params: { publishStatus:'OPEN' } })
    jobs.value = rows.filter(job => enterpriseId != null
      ? job.enterpriseId === enterpriseId : companyName && job.companyName === companyName)
  } catch {
    failed.value = true
  } finally {
    loading.value = false
  }
}
onMounted(load)
</script>

<style src="./detailSheet.css"></style>
<style scoped>
.identity,.meta,.meta span,.toolbar,h3,.vacancy { display:flex; align-items:center; gap:8px; }
.identity { gap:14px; min-width:0; }
.brand { background:#eaf3ff; color:#1677d2; border-radius:12px; width:52px; height:52px; font-size:27px; flex:none; }
h2,h3,p { margin:0; overflow-wrap:anywhere; }
h2 { font-size:21px; }
.meta { flex-wrap:wrap; gap:6px 16px; font-size:13px; color:#52647b; margin-top:9px; }
.meta span { gap:5px; }
h3 { font-size:16px; }
h3 .el-icon { font-size:19px; color:var(--el-color-primary); }
p { margin-top:12px; line-height:1.75; color:#475569; white-space:pre-wrap; }
.toolbar { justify-content:space-between; flex-wrap:wrap; margin-bottom:10px; }
.vacancy { border:0; background:transparent; padding:15px 8px; width:calc(100% + 16px); margin:0 -8px;
  color:inherit; font:inherit; text-align:left; cursor:pointer; border-top:1px solid #edf1f6; }
.vacancy:last-child { padding-bottom:6px; }
.vacancy:hover,.vacancy:focus-visible { color:#1677d2; background:#f2f7fe; }
.position { flex:1; overflow-wrap:anywhere; }
strong { font-size:15px; font-weight:600; }
.conditions { display:block; font-size:13px; color:#64748b; margin-top:6px; }
.vacancy b { color:#1677d2; font-size:16px; white-space:nowrap; }
.vacancy .el-icon { color:#94a3b8; }
@media(max-width:480px) {
  .brand { width:40px; height:40px; font-size:22px; }
  .identity { align-items:flex-start; }
  .conditions { font-size:12px; }
}
</style>
