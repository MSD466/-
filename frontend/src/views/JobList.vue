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
    </el-card>

    <el-card>
      <el-table :data="jobs" stripe border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="title" label="岗位名称" min-width="180" />
        <el-table-column prop="companyName" label="所属企业" width="170" />
        <el-table-column prop="city" label="城市" width="80" />
        <el-table-column label="薪资(K)" width="95">
          <template #default="{ row }">{{ row.salaryMin }}-{{ row.salaryMax }}K</template>
        </el-table-column>
        <el-table-column prop="minEducation" label="学历" width="75" />
        <el-table-column prop="minWorkYears" label="年限" width="75" />
        <el-table-column label="必备技能" min-width="190">
          <template #default="{ row }">
            <el-tag v-for="s in parseJson(row.requiredSkillsJson)" :key="s" size="small" type="primary" style="margin:2px;">{{ s }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="AI虚假招聘预检" width="130">
          <template #default="{ row }">
            <el-tooltip :content="row.aiRiskReason || '无风险说明'">
              <el-tag :type="row.aiRiskLevel === 'HIGH' ? 'danger' : (row.aiRiskLevel === 'MEDIUM' ? 'warning' : 'success')">
                {{ row.aiRiskLevel }} ({{ row.aiRiskScore }})
              </el-tag>
            </el-tooltip>
          </template>
        </el-table-column>
        <el-table-column v-if="role === 'ADMIN'" prop="auditStatus" label="审核状态" width="100" />
        <el-table-column v-if="role === 'JOB_SEEKER'" label="求职操作" width="190" fixed="right">
          <template #default="{ row }">
            <el-button type="success" size="small" @click="startDirectChat(row)">立即沟通</el-button>
            <el-button type="primary" size="small" @click="openApply(row)">一键投递</el-button>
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

    <!-- 求职者一键投递弹窗 -->
    <el-dialog v-model="applyDialog" title="选择个人简历投递该岗位" width="440px">
      <div style="margin-bottom:12px;color:#475569;">投递岗位：<strong>{{ applyingJob?.title }}</strong></div>
      <el-select v-model="selectedResumeId" placeholder="请选择要投递的个人简历" style="width:100%;">
        <el-option v-for="r in myResumes" :key="r.id" :label="`${r.candidateName} - ${r.fileName}`" :value="r.id" />
      </el-select>
      <template #footer>
        <el-button @click="applyDialog = false">取消</el-button>
        <el-button type="primary" :disabled="!selectedResumeId" @click="confirmApply">确认投递</el-button>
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
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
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
const applyingJob = ref(null)
const selectedResumeId = ref(null)

const jobForm = ref({
  title: '', city: '桂林', salaryMin: 10, salaryMax: 16, minEducation: '本科', minWorkYears: 1,
  requiredSkills: ['Java', 'Spring Boot'], bonusSkills: ['Vue 3'], responsibilities: '', requirements: ''
})
const newSkill = ref({ tagName: '', category: 'FRAMEWORK', synonymsJson: '[]', weight: 1.0 })

const parseJson = (s) => { try { return JSON.parse(s || '[]') } catch { return [] } }
const loadJobs = async () => { jobs.value = await http.get('/jobs', { params: query.value }) }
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

const openApply = async (job) => {
  applyingJob.value = job
  myResumes.value = await http.get('/resumes')
  if (myResumes.value.length === 0) {
    ElMessage.warning('请先前往“我的简历与校对”上传至少一份个人简历')
    return
  }
  selectedResumeId.value = myResumes.value[0].id
  applyDialog.value = true
}

const confirmApply = async () => {
  await http.post('/applications', { jobId: applyingJob.value.id, resumeId: selectedResumeId.value })
  ElMessage.success('投递成功！可在“我的投递与面试进度”中跟踪状态')
  applyDialog.value = false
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
  if (role.value !== 'JOB_SEEKER') loadSkills()
})
</script>
