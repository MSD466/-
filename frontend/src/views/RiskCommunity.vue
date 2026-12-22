<template>
  <el-row :gutter="16">
    <!-- 左侧：求职者看“话术AI风险检测”，管理员看“AI风控日志人工复核”，企业端不显示左侧 -->
    <el-col v-if="role === 'JOB_SEEKER'" :span="10">
      <el-card>
        <template #header><span>招聘话术 AI 防骗检测（招转培 / 押金 / 刷单识别）</span></template>
        <el-input v-model="scriptText" type="textarea" :rows="5" placeholder="粘贴招聘方聊天话术或岗位宣传语，AI 将立即为您识别是否存在求职诈骗风险..." />
        <el-button type="danger" style="margin-top:12px;" :loading="analyzing" @click="analyzeScript">立即 AI 风险检测</el-button>

        <div v-if="lastResult" style="margin-top:16px;padding:12px;background:#fef2f2;border-radius:8px;border:1px solid #fecaca;">
          <div>
            <strong>风险等级：</strong>
            <el-tag :type="lastResult.aiRiskLevel === 'HIGH' ? 'danger' : (lastResult.aiRiskLevel === 'MEDIUM' ? 'warning' : 'success')">
              {{ lastResult.aiRiskLevel }} ({{ lastResult.aiRiskScore }}分)
            </el-tag>
          </div>
          <div style="margin-top:8px;font-size:13px;line-height:1.6;"><strong>分析建议：</strong>{{ lastResult.aiAnalysis }}</div>
        </div>
      </el-card>
    </el-col>

    <el-col v-if="role === 'ADMIN'" :span="11">
      <el-card>
        <template #header><span>虚假招聘 AI 风控日志与管理员复核</span></template>
        <el-table :data="riskLogs" size="small" border stripe>
          <el-table-column prop="aiRiskLevel" label="等级" width="75" />
          <el-table-column prop="aiRiskScore" label="分值" width="55" />
          <el-table-column prop="contentText" label="检测内容摘要" show-overflow-tooltip />
          <el-table-column prop="reviewStatus" label="复核状态" width="115" />
          <el-table-column label="复核裁决" width="130">
            <template #default="{ row }">
              <el-button size="small" type="danger" link @click="reviewLog(row.id, 'CONFIRMED_FRAUD')">确认违规</el-button>
              <el-button size="small" type="success" link @click="reviewLog(row.id, 'CLEARED')">放行</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-col>

    <!-- 右侧（企业端为全宽）：求职避雷社区 -->
    <el-col :span="role === 'ENTERPRISE' ? 24 : (role === 'ADMIN' ? 13 : 14)">
      <el-card>
        <template #header>
          <div style="display:flex;justify-content:space-between;align-items:center;">
            <span>{{ communityTitle }}</span>
            <el-button v-if="role === 'JOB_SEEKER'" type="primary" size="small" @click="postDialog = true">发布避雷帖</el-button>
          </div>
        </template>

        <el-table :data="posts" border stripe>
          <el-table-column prop="companyName" label="涉及企业" width="160" />
          <el-table-column prop="title" label="标题" width="180" />
          <el-table-column prop="content" label="避雷详情" show-overflow-tooltip />
          <el-table-column prop="postStatus" label="帖子状态" width="95" />
          <el-table-column prop="appealStatus" label="申诉状态" width="95" />
          <el-table-column v-if="role === 'ENTERPRISE'" label="企业操作" width="110">
            <template #default="{ row }">
              <el-button size="small" link type="warning" @click="submitAppeal(row.id)">提交申诉</el-button>
            </template>
          </el-table-column>
          <el-table-column v-if="role === 'ADMIN'" label="申诉裁决" width="140">
            <template #default="{ row }">
              <template v-if="row.appealStatus === 'PENDING'">
                <el-button size="small" link type="success" @click="handleAppeal(row.id, 'APPROVED')">通过隐藏</el-button>
                <el-button size="small" link type="danger" @click="handleAppeal(row.id, 'REJECTED')">驳回</el-button>
              </template>
              <span v-else style="color:#94a3b8;font-size:12px;">无需处理</span>
            </template>
          </el-table-column>
        </el-table>
      </el-card>
    </el-col>

    <el-dialog v-model="postDialog" title="发布求职避雷经验帖" width="500px">
      <el-form :model="postForm" label-width="80px">
        <el-form-item label="企业名称"><el-input v-model="postForm.companyName" /></el-form-item>
        <el-form-item label="标题"><el-input v-model="postForm.title" /></el-form-item>
        <el-form-item label="详情"><el-input v-model="postForm.content" type="textarea" :rows="4" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="postDialog = false">取消</el-button>
        <el-button type="primary" @click="createPost">发布</el-button>
      </template>
    </el-dialog>
  </el-row>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()
const role = computed(() => userStore.role)
const communityTitle = computed(() => ({
  JOB_SEEKER: '求职避雷社区（经验分享与风险预警）',
  ENTERPRISE: '求职避雷社区（企业声明与不实信息申诉）',
  ADMIN: '避雷社区帖子监管与企业申诉裁决'
}[role.value] || '求职避雷社区'))

const scriptText = ref('')
const analyzing = ref(false)
const lastResult = ref(null)
const riskLogs = ref([])
const posts = ref([])
const postDialog = ref(false)
const postForm = ref({ companyName: '', title: '', content: '', riskTagsJson: '["避雷反馈"]' })

const loadData = async () => {
  if (role.value === 'ADMIN') {
    riskLogs.value = await http.get('/risk/logs')
  }
  posts.value = await http.get('/community/posts')
}

const analyzeScript = async () => {
  if (!scriptText.value.trim()) return
  analyzing.value = true
  try {
    lastResult.value = await http.post('/risk/analyze-script', { contentText: scriptText.value })
  } finally { analyzing.value = false }
}

const reviewLog = async (id, status) => {
  await http.post(`/risk/logs/${id}/review`, { reviewStatus: status, reviewRemark: '管理员人工复核完成' })
  ElMessage.success('复核完成')
  await loadData()
}

const createPost = async () => {
  await http.post('/community/posts', postForm.value)
  ElMessage.success('避雷帖发布成功')
  postDialog.value = false
  await loadData()
}

const submitAppeal = async (id) => {
  const { value } = await ElMessageBox.prompt('请输入企业申诉理由与证明说明', '提交申诉')
  await http.post(`/community/posts/${id}/appeal`, { appealContent: value })
  ElMessage.success('申诉已提交，等待管理员裁决')
  await loadData()
}

const handleAppeal = async (id, status) => {
  await http.post(`/community/posts/${id}/handle-appeal`, { appealStatus: status, adminRemark: '管理员核实裁决' })
  ElMessage.success('申诉裁决完成')
  await loadData()
}

onMounted(loadData)
</script>
