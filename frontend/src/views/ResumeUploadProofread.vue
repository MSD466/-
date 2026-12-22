<template>
  <div>
    <!-- 求职者端：个人简历上传与大模型结构化解析 -->
    <el-card v-if="isJobSeeker" style="margin-bottom:16px;">
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center;">
          <span>个人简历上传（PDF / Word）与大模型结构化解析</span>
          <el-button type="success" plain size="small" @click="textDialog = true">在线粘贴简历文本快速解析</el-button>
        </div>
      </template>

      <el-upload
        drag
        multiple
        :auto-upload="false"
        :file-list="fileList"
        :on-change="(_, files) => (fileList = files)"
        accept=".pdf,.doc,.docx,.txt"
      >
        <div style="padding:12px;">拖拽或点击选择 PDF / Word 简历文件，自动提取结构化信息</div>
      </el-upload>
      <div style="margin-top:12px;">
        <el-button type="primary" :loading="uploading" :disabled="fileList.length === 0" @click="submitBatch">
          开始解析 ({{ fileList.length }} 份)
        </el-button>
        <el-input v-model="keyword" placeholder="按姓名/学校/专业/技能搜索" style="width:260px;margin-left:16px;" clearable @keyup.enter="loadList" />
        <el-button style="margin-left:8px;" @click="loadList">查询</el-button>
      </div>
    </el-card>

    <!-- 企业 HR 端：仅展示搜索栏与前往智能匹配入口（移除上传功能） -->
    <el-card v-else style="margin-bottom:16px;">
      <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:12px;">
        <div style="display:flex;align-items:center;gap:8px;flex-wrap:wrap;">
          <el-input
            v-model="keyword"
            placeholder="按姓名/学校/专业/技能/来源岗位搜索"
            style="width:300px;"
            clearable
            @keyup.enter="loadList"
          />
          <el-button type="primary" @click="loadList">查询</el-button>
        </div>
        <div style="display:flex;align-items:center;gap:10px;">
          <span style="font-size:13px;color:#64748b;">在「候选人智能匹配」中筛选到合适人选后，可一键收入本简历库</span>
          <el-button type="primary" plain @click="router.push('/matches')">去挑选候选人</el-button>
        </div>
      </div>
    </el-card>

    <el-card>
      <el-empty
        v-if="!isJobSeeker && resumes.length === 0"
        description="候选人简历库暂为空，请前往「候选人智能匹配」挑选合适人选加入简历库"
      >
        <el-button type="primary" @click="router.push('/matches')">前往候选人智能匹配</el-button>
      </el-empty>

      <el-table v-else :data="resumes" stripe border>
        <el-table-column prop="id" label="ID" width="60" />
        <el-table-column prop="candidateName" label="候选人" width="100" />
        <el-table-column prop="highestEducation" label="学历" width="80" />
        <el-table-column prop="school" label="毕业院校" width="160" />
        <el-table-column prop="major" label="专业" width="140" />
        <el-table-column prop="workYears" label="年限(年)" width="90" />
        <el-table-column label="标准化技能标签" min-width="220">
          <template #default="{ row }">
            <el-tag v-for="s in parseJson(row.skillsJson)" :key="s" size="small" style="margin:2px;">{{ s }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column v-if="!isJobSeeker" label="来源匹配岗位" min-width="160">
          <template #default="{ row }">
            <span>{{ row.sourceJobTitle || '-' }}</span>
          </template>
        </el-table-column>
        <el-table-column v-if="!isJobSeeker" label="匹配分" width="95">
          <template #default="{ row }">
            <el-tag v-if="row.matchScore != null" :type="Number(row.matchScore) >= 85 ? 'success' : 'primary'" size="small">
              {{ row.matchScore }} 分
            </el-tag>
            <span v-else>-</span>
          </template>
        </el-table-column>
        <el-table-column v-if="isJobSeeker" prop="parseSource" label="抽取引擎" width="120" />
        <el-table-column v-if="isJobSeeker" label="校对状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.proofreadStatus === 'VERIFIED' ? 'success' : 'warning'">
              {{ row.proofreadStatus === 'VERIFIED' ? '已校对' : '待校对' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" :width="isJobSeeker ? 220 : 260" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openProofread(row)">
              {{ isJobSeeker ? '校对/详情' : '查看详情' }}
            </el-button>
            <el-button v-if="isJobSeeker" link type="primary"
              @click="router.push({ path: '/jobs', query: { resumeId: row.id, sort: 'match' } })">看推荐</el-button>
            <el-tooltip v-if="role === 'ENTERPRISE'" :disabled="canChat(row)" content="候选人没有可用的站内求职者账号，暂时无法沟通">
              <span style="margin:0 12px">
                <el-button link type="success" :disabled="!canChat(row)" @click="chatWithCandidate(row)">立即沟通</el-button>
              </span>
            </el-tooltip>
            <el-button v-if="isJobSeeker" type="danger" link @click="removeResume(row.id)">删除</el-button>
            <el-button v-else type="danger" link @click="removeFromLibrary(row)">移出简历库</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <!-- 原文与抽取结果左右对照抽屉（求职者可校对保存，HR 为只读查看） -->
    <el-drawer
      v-model="drawerVisible"
      :title="isJobSeeker ? '简历抽取结果人工校对工作台（左：提取原文 / 右：结构化字段）' : '候选人简历详情（左：简历原文 / 右：结构化信息）'"
      size="78%"
    >
      <el-row :gutter="20" v-if="editing">
        <el-col :span="11">
          <el-card shadow="never" style="background:#f8fafc;">
            <template #header><span>文档提取原文（{{ editing.fileName }}）</span></template>
            <pre style="white-space:pre-wrap;font-size:13px;line-height:1.7;max-height:65vh;overflow:auto;">{{ editing.rawText }}</pre>
          </el-card>
        </el-col>
        <el-col :span="13">
          <el-form :model="editing" label-width="95px" size="small" :disabled="!isJobSeeker">
            <el-row :gutter="10">
              <el-col :span="12"><el-form-item label="姓名"><el-input v-model="editing.candidateName" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="最高学历">
                <el-select v-model="editing.highestEducation" style="width:100%;">
                  <el-option v-for="e in ['大专','本科','硕士','博士','其他']" :key="e" :label="e" :value="e" />
                </el-select>
              </el-form-item></el-col>
              <el-col :span="12"><el-form-item label="毕业院校"><el-input v-model="editing.school" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="专业"><el-input v-model="editing.major" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="工作年限"><el-input-number v-model="editing.workYears" :step="0.5" :min="0" style="width:100%;" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="期望城市"><el-input v-model="editing.expectedCity" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="期望岗位"><el-input v-model="editing.expectedPosition" /></el-form-item></el-col>
              <el-col :span="12"><el-form-item label="期望薪资"><el-input v-model="editing.expectedSalary" /></el-form-item></el-col>
            </el-row>
            <el-form-item label="技能(JSON)"><el-input v-model="editing.skillsJson" type="textarea" :rows="2" /></el-form-item>
            <el-form-item label="项目经历"><el-input v-model="editing.projectExperienceJson" type="textarea" :rows="4" /></el-form-item>
            <el-form-item label="个人总结"><el-input v-model="editing.selfEvaluation" type="textarea" :rows="3" /></el-form-item>
            <el-form-item v-if="isJobSeeker">
              <el-button type="primary" @click="saveProofread">确认校对无误并入库 (VERIFIED)</el-button>
            </el-form-item>
          </el-form>
        </el-col>
      </el-row>
    </el-drawer>

    <!-- 文本快速解析弹窗（仅求职者可用） -->
    <el-dialog v-if="isJobSeeker" v-model="textDialog" title="粘贴简历原文快速抽取" width="560px">
      <el-form label-position="top">
        <el-form-item label="简历文件名"><el-input v-model="plainForm.fileName" placeholder="如：陈明_Java开发.txt" /></el-form-item>
        <el-form-item label="简历原文"><el-input v-model="plainForm.rawText" type="textarea" :rows="6" placeholder="粘贴个人简历纯文本..." /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="textDialog = false">取消</el-button>
        <el-button type="primary" @click="submitPlainText">立即抽取</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const router = useRouter()
const userStore = useUserStore()
const role = computed(() => userStore.role)
const isJobSeeker = computed(() => role.value === 'JOB_SEEKER')

function canChat(row) {
  return Number(row.candidateUserId) > 0 && Number(row.candidateUserId) !== Number(userStore.userInfo?.userId)
}
function chatWithCandidate(row) {
  if (!canChat(row)) return
  router.push({ path: '/direct-chat', query: {
    peerUserId: row.candidateUserId, resumeId: row.id, jobId: row.sourceJobId || undefined
  } })
}

const resumes = ref([])
const fileList = ref([])
const uploading = ref(false)
const keyword = ref('')
const drawerVisible = ref(false)
const editing = ref(null)
const textDialog = ref(false)
const plainForm = ref({ fileName: '陈明_后端开发.txt', rawText: '' })

const parseJson = (str) => { try { return JSON.parse(str || '[]') } catch { return [] } }

const loadList = async () => {
  const url = isJobSeeker.value ? '/resumes' : '/resumes/library'
  resumes.value = await http.get(url, { params: { keyword: keyword.value } })
}

const submitBatch = async () => {
  const fd = new FormData()
  fileList.value.forEach((f) => fd.append('files', f.raw))
  uploading.value = true
  try {
    await http.post('/resumes/batch-upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
    ElMessage.success('解析完成')
    fileList.value = []
    await loadList()
  } finally {
    uploading.value = false
  }
}

const submitPlainText = async () => {
  await http.post('/resumes/parse-text', plainForm.value)
  ElMessage.success('解析入库成功')
  textDialog.value = false
  await loadList()
}

const openProofread = (row) => {
  editing.value = { ...row }
  drawerVisible.value = true
}

const saveProofread = async () => {
  await http.put(`/resumes/${editing.value.id}/proofread`, editing.value)
  ElMessage.success('校对结果已保存')
  drawerVisible.value = false
  await loadList()
}

const removeResume = async (id) => {
  await http.delete(`/resumes/${id}`)
  ElMessage.success('已删除')
  await loadList()
}

const removeFromLibrary = async (row) => {
  await ElMessageBox.confirm(`确认将「${row.candidateName}」移出本企业候选人简历库吗？`, '提示', {
    confirmButtonText: '确定移出',
    cancelButtonText: '取消',
    type: 'warning'
  })
  await http.delete(`/resumes/library/${row.id}`)
  ElMessage.success('已移出候选人简历库')
  await loadList()
}

onMounted(loadList)
</script>
