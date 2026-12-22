<template>
  <!-- ==================== 求职者端：可视化投递与面试进度 ==================== -->
  <div v-if="role === 'JOB_SEEKER'">
    <el-row :gutter="16" style="margin-bottom:16px;">
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="全部投递" :value="applications.length" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="初筛通过" :value="countByStage('SCREENED')" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="收到面试邀请" :value="countByStage('INTERVIEW')" />
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="已获 Offer" :value="countByStage('OFFER')" />
        </el-card>
      </el-col>
    </el-row>

    <el-card>
      <template #header>
        <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:10px;">
          <span style="font-weight:600;">我的投递与面试进度（与企业 HR 推进状态实时同步）</span>
          <div style="display:flex;gap:8px;align-items:center;">
            <el-radio-group v-model="filterStage" size="small">
              <el-radio-button value="">全部</el-radio-button>
              <el-radio-button v-for="s in stageOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio-button>
            </el-radio-group>
            <el-button size="small" type="primary" plain @click="loadAll">刷新进度</el-button>
          </div>
        </div>
      </template>

      <el-empty v-if="filteredApps.length === 0" description="暂无符合条件的投递记录，可前往“岗位浏览与一键投递”投递简历" />

      <div v-else style="display:flex;flex-direction:column;gap:16px;">
        <el-card v-for="item in filteredApps" :key="item.id" shadow="hover" style="border-left:4px solid #3b82f6;">
          <!-- 头部：岗位 + 企业 + 匹配分 + 状态 -->
          <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;margin-bottom:14px;">
            <div>
              <span style="font-size:17px;font-weight:700;color:#0f172a;">{{ item.jobTitle }}</span>
              <el-tag size="small" type="info" style="margin-left:10px;">{{ item.companyName || '认证招聘企业' }}</el-tag>
              <el-tag v-if="item.jobCity" size="small" effect="plain" style="margin-left:6px;">{{ item.jobCity }}</el-tag>
            </div>
            <div style="display:flex;align-items:center;gap:10px;">
              <el-tag v-if="item.matchScoreSnapshot" type="success" effect="plain">匹配度 {{ item.matchScoreSnapshot }} 分</el-tag>
              <el-tag :type="stageType(item.stage)" effect="dark">{{ stageLabel(item.stage) }}</el-tag>
              <span style="font-size:12px;color:#94a3b8;">更新于 {{ formatDateTime(item.updatedAt) }}</span>
            </div>
          </div>

          <!-- 可视化进度步骤条 -->
          <el-steps
            :active="stepIndex(item.stage)"
            :finish-status="item.stage === 'REJECTED' ? 'error' : 'success'"
            align-center
            style="margin:12px 0 16px;"
          >
            <el-step title="已投递" description="简历已送达企业" />
            <el-step title="初筛通过" description="HR 认可简历匹配度" />
            <el-step title="面试中" :description="item.interviewTime ? formatDateTime(item.interviewTime) : '等待安排面试'" />
            <el-step
              :title="item.stage === 'REJECTED' ? '流程终止' : '已录用 (Offer)'"
              :status="item.stage === 'REJECTED' ? 'error' : undefined"
              :description="item.stage === 'REJECTED' ? '暂未通过，继续加油' : '恭喜获得录用通知'"
            />
          </el-steps>

          <!-- 面试邀请专属高亮卡片 -->
          <div
            v-if="item.stage === 'INTERVIEW' || item.interviewTime || item.interviewer"
            style="background:#eff6ff;border:1px solid #bfdbfe;border-radius:8px;padding:12px 16px;margin-bottom:10px;"
          >
            <div style="display:flex;justify-content:space-between;align-items:center;flex-wrap:wrap;gap:8px;">
              <div style="font-weight:600;color:#1d4ed8;">📅 面试安排详情</div>
              <div v-if="item.stage === 'INTERVIEW'" style="display:flex;gap:8px;">
                <el-button size="small" type="success" @click="replyInterview(item, 'ACCEPT')">确认参加面试</el-button>
                <el-button size="small" type="warning" plain @click="replyInterview(item, 'RESCHEDULE')">申请改期</el-button>
              </div>
            </div>
            <el-descriptions :column="3" size="small" style="margin-top:8px;">
              <el-descriptions-item label="面试时间">{{ formatDateTime(item.interviewTime) || '待定' }}</el-descriptions-item>
              <el-descriptions-item label="面试官">{{ item.interviewer || '待定' }}</el-descriptions-item>
              <el-descriptions-item label="地点/会议链接">{{ item.interviewLocation || '待通知' }}</el-descriptions-item>
            </el-descriptions>
          </div>

          <!-- Offer 喜报 -->
          <el-alert
            v-if="item.stage === 'OFFER'"
            title="🎉 恭喜！企业已将您的状态推进至【已录用 (Offer)】，请留意下方 HR 录用说明与入职沟通。"
            type="success"
            :closable="false"
            show-icon
            style="margin-bottom:10px;"
          />

          <!-- 企业反馈 / 互动记录 -->
          <div style="background:#f8fafc;border-radius:6px;padding:10px 14px;font-size:13px;color:#334155;white-space:pre-line;line-height:1.6;">
            <strong>HR 跟进与互动记录：</strong>{{ item.interviewNote || '企业暂未填写额外备注，请保持电话或站内直聊畅通。' }}
          </div>
        </el-card>
      </div>
    </el-card>
  </div>

  <!-- ==================== 企业 HR 端：面试漏斗推进 + 标签化人才库 ==================== -->
  <div v-else>
    <el-tabs v-model="activeTab" type="border-card">
      <el-tab-pane label="候选人投递流转与面试筛选漏斗" name="applications">
        <!-- 漏斗阶段快捷筛选条 -->
        <div style="display:flex;gap:10px;flex-wrap:wrap;margin-bottom:16px;align-items:center;">
          <el-tag
            :effect="filterStage === '' ? 'dark' : 'plain'"
            style="cursor:pointer;padding:8px 14px;height:auto;font-size:13px;"
            @click="filterStage = ''"
          >
            全部 ({{ applications.length }})
          </el-tag>
          <el-tag
            v-for="s in stageOptions"
            :key="s.value"
            :type="stageType(s.value)"
            :effect="filterStage === s.value ? 'dark' : 'plain'"
            style="cursor:pointer;padding:8px 14px;height:auto;font-size:13px;"
            @click="filterStage = s.value"
          >
            {{ s.label }} ({{ countByStage(s.value) }})
          </el-tag>
          <el-button size="small" style="margin-left:auto;" @click="loadAll">刷新列表</el-button>
        </div>

        <el-table :data="filteredApps" border stripe>
          <el-table-column prop="id" label="ID" width="55" />
          <el-table-column prop="candidateName" label="候选人" width="95" />
          <el-table-column prop="jobTitle" label="投递岗位" min-width="170" />
          <el-table-column label="匹配分" width="90">
            <template #default="{ row }">
              <el-tag v-if="row.matchScoreSnapshot" :type="row.matchScoreSnapshot >= 85 ? 'success' : 'primary'" size="small">
                {{ row.matchScoreSnapshot }} 分
              </el-tag>
              <span v-else>-</span>
            </template>
          </el-table-column>
          <el-table-column label="当前漏斗阶段" width="120">
            <template #default="{ row }">
              <el-tag :type="stageType(row.stage)" effect="dark">{{ stageLabel(row.stage) }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column label="面试安排" min-width="190">
            <template #default="{ row }">
              <div v-if="row.interviewTime || row.interviewer" style="font-size:12px;line-height:1.5;">
                <div v-if="row.interviewTime"><strong>时间：</strong>{{ formatDateTime(row.interviewTime) }}</div>
                <div v-if="row.interviewer"><strong>面试官：</strong>{{ row.interviewer }}</div>
                <div v-if="row.interviewLocation"><strong>地点：</strong>{{ row.interviewLocation }}</div>
              </div>
              <span v-else style="color:#94a3b8;font-size:12px;">暂未安排</span>
            </template>
          </el-table-column>
          <el-table-column label="跟进记录 / 求职者回复" min-width="210">
            <template #default="{ row }">
              <div v-if="candidateReplyTag(row.interviewNote)" style="margin-bottom:4px;">
                <el-tag :type="candidateReplyTag(row.interviewNote).type" size="small">
                  {{ candidateReplyTag(row.interviewNote).text }}
                </el-tag>
              </div>
              <div style="font-size:12px;color:#475569;white-space:pre-line;">{{ row.interviewNote || '无备注' }}</div>
            </template>
          </el-table-column>
          <el-table-column label="推进操作" width="210" fixed="right">
            <template #default="{ row }">
              <el-button size="small" type="primary" @click="openAdvanceDialog(row)">推进阶段 / 约面</el-button>
              <el-button size="small" type="success" plain @click="quickToTalentPool(row)">入人才库</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>

      <el-tab-pane label="标签化企业人才库" name="talentPool">
        <div style="margin-bottom:12px;display:flex;gap:8px;flex-wrap:wrap;">
          <el-select v-model="talentForm.resumeId" placeholder="选择候选人入库" style="width:180px;">
            <el-option v-for="r in resumes" :key="r.id" :label="r.candidateName" :value="r.id" />
          </el-select>
          <el-select v-model="talentForm.talentGrade" style="width:90px;">
            <el-option label="A级" value="A" /><el-option label="B级" value="B" /><el-option label="C级" value="C" />
          </el-select>
          <el-input v-model="talentForm.customTagsJson" placeholder='标签JSON 如 ["高潜","Java"]' style="width:240px;" />
          <el-input v-model="talentForm.followUpNote" placeholder="HR跟进备注" style="flex:1;" />
          <el-button type="success" @click="saveTalent">沉淀至人才库</el-button>
        </div>

        <el-table :data="talentPool" border stripe>
          <el-table-column prop="candidateName" label="候选人" width="110" />
          <el-table-column prop="highestEducation" label="学历" width="80" />
          <el-table-column prop="school" label="院校" width="160" />
          <el-table-column prop="talentGrade" label="评级" width="70" />
          <el-table-column prop="customTagsJson" label="企业标签" width="220" />
          <el-table-column prop="followUpNote" label="跟进备注" />
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- 企业 HR 专属：推进阶段与安排面试弹窗 -->
    <el-dialog v-model="advanceDialog" title="推进候选人筛选阶段（同步通知求职者）" width="560px">
      <el-form v-if="advanceForm" :model="advanceForm" label-width="100px">
        <el-form-item label="候选人/岗位">
          <strong>{{ advanceForm.candidateName }}</strong> · {{ advanceForm.jobTitle }}
        </el-form-item>

        <el-form-item label="目标阶段">
          <el-radio-group v-model="advanceForm.stage" @change="onStageChange">
            <el-radio-button v-for="s in stageOptions" :key="s.value" :value="s.value">{{ s.label }}</el-radio-button>
          </el-radio-group>
        </el-form-item>

        <!-- 面试阶段专属安排表单 -->
        <template v-if="advanceForm.stage === 'INTERVIEW'">
          <el-form-item label="面试时间" required>
            <el-date-picker
              v-model="advanceForm.interviewTime"
              type="datetime"
              placeholder="请选择面试日期与时间"
              value-format="YYYY-MM-DDTHH:mm:ss"
              style="width:100%;"
            />
          </el-form-item>
          <el-form-item label="面试官" required>
            <el-input v-model="advanceForm.interviewer" placeholder="如：王技术总监 / 李研发经理" />
          </el-form-item>
          <el-form-item label="地点/会议号" required>
            <el-input v-model="advanceForm.interviewLocation" placeholder="如：腾讯会议 888-666-2027 或 公司3楼会议室" />
          </el-form-item>
        </template>

        <!-- 快捷评语模板 -->
        <el-form-item label="快捷备注">
          <div style="display:flex;gap:6px;flex-wrap:wrap;">
            <el-tag
              v-for="tpl in currentTemplates"
              :key="tpl"
              style="cursor:pointer;"
              effect="plain"
              @click="advanceForm.interviewNote = tpl"
            >
              + {{ tpl }}
            </el-tag>
          </div>
        </el-form-item>

        <el-form-item :label="noteLabel">
          <el-input
            v-model="advanceForm.interviewNote"
            type="textarea"
            :rows="3"
            placeholder="填写面试通知、评价、Offer说明或淘汰原因，求职者端将同步可见"
          />
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="advanceDialog = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="confirmAdvance">确认推进并同步求职者</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()
const role = computed(() => userStore.role)
const activeTab = ref('applications')
const filterStage = ref('')
const resumes = ref([])
const applications = ref([])
const talentPool = ref([])
const talentForm = ref({ resumeId: null, talentGrade: 'A', customTagsJson: '["高潜储备"]', followUpNote: '' })

const advanceDialog = ref(false)
const advanceForm = ref(null)
const saving = ref(false)

const stageOptions = [
  { value: 'APPLIED', label: '已投递' },
  { value: 'SCREENED', label: '初筛通过' },
  { value: 'INTERVIEW', label: '面试中' },
  { value: 'OFFER', label: '已录用' },
  { value: 'REJECTED', label: '已淘汰' }
]
const stageLabel = (s) => stageOptions.find((x) => x.value === s)?.label || s
const stageType = (s) => ({ OFFER: 'success', INTERVIEW: 'primary', SCREENED: 'warning', REJECTED: 'danger' }[s] || 'info')

const stepIndex = (stage) => ({ APPLIED: 1, SCREENED: 2, INTERVIEW: 3, OFFER: 4, REJECTED: 3 }[stage] || 1)
const countByStage = (stage) => applications.value.filter((a) => a.stage === stage).length
const filteredApps = computed(() => (
  filterStage.value ? applications.value.filter((a) => a.stage === filterStage.value) : applications.value
))

const noteTemplates = {
  APPLIED: ['已收到简历，正在评估中'],
  SCREENED: ['简历匹配度高，初筛通过，HR 近期将联系约面', '专业与技术栈契合，建议尽快安排技术初面'],
  INTERVIEW: ['已安排一面技术评估，请提前5分钟进入会议室并准备好项目介绍', '复试沟通业务架构与团队协作，请准时参加'],
  OFFER: ['恭喜通过全部面试！正式录用，薪资与入职材料已发送至邮箱，请查收确认'],
  REJECTED: ['暂与当前岗位经验要求存在差距，已纳入企业人才库后续优先关注', '该岗位已录满，感谢您的投递']
}

const currentTemplates = computed(() => noteTemplates[advanceForm.value?.stage] || [])
const noteLabel = computed(() => ({
  INTERVIEW: '面试通知/备注',
  OFFER: '录用Offer说明',
  REJECTED: '淘汰原因说明'
}[advanceForm.value?.stage] || '跟进记录'))

const formatDateTime = (val) => {
  if (!val) return ''
  return String(val).replace('T', ' ').slice(0, 16)
}

const candidateReplyTag = (note) => {
  if (!note) return null
  if (note.includes('【求职者申请改期')) return { text: '求职者申请改期', type: 'warning' }
  if (note.includes('【求职者已确认参加面试')) return { text: '求职者已确认参加', type: 'success' }
  return null
}

const loadAll = async () => {
  applications.value = await http.get('/applications')
  if (role.value === 'ENTERPRISE') {
    resumes.value = await http.get('/resumes')
    talentPool.value = await http.get('/talent-pool')
  }
}

const openAdvanceDialog = (row) => {
  advanceForm.value = {
    id: row.id,
    candidateName: row.candidateName,
    jobTitle: row.jobTitle,
    stage: row.stage,
    interviewTime: row.interviewTime || '',
    interviewer: row.interviewer || '',
    interviewLocation: row.interviewLocation || '',
    interviewNote: row.interviewNote || ''
  }
  advanceDialog.value = true
}

const onStageChange = (newStage) => {
  if (newStage === 'INTERVIEW' && !advanceForm.value.interviewLocation) {
    advanceForm.value.interviewLocation = '腾讯会议（待填入会议号）'
  }
}

const confirmAdvance = async () => {
  if (advanceForm.value.stage === 'INTERVIEW') {
    if (!advanceForm.value.interviewTime || !advanceForm.value.interviewer || !advanceForm.value.interviewLocation) {
      ElMessage.warning('推进至“面试中”时，请完整填写面试时间、面试官与地点/会议号')
      return
    }
  }
  saving.value = true
  try {
    await http.put(`/applications/${advanceForm.value.id}/stage`, {
      stage: advanceForm.value.stage,
      interviewTime: advanceForm.value.interviewTime || null,
      interviewer: advanceForm.value.interviewer || null,
      interviewLocation: advanceForm.value.interviewLocation || null,
      interviewNote: advanceForm.value.interviewNote || ''
    })
    ElMessage.success('阶段已推进，求职者端已实时同步')
    advanceDialog.value = false
    await loadAll()
  } finally {
    saving.value = false
  }
}

const replyInterview = async (item, action) => {
  if (action === 'ACCEPT') {
    await http.put(`/applications/${item.id}/candidate-reply`, { action: 'ACCEPT', message: '我将准时参加面试，感谢邀请！' })
    ElMessage.success('已确认参加面试，企业 HR 将同步看到')
    await loadAll()
  } else {
    const { value } = await ElMessageBox.prompt('请填写您期望改期的时间或说明', '申请面试改期', {
      inputPlaceholder: '例如：明天下午 15:00-17:00 方便参加'
    })
    await http.put(`/applications/${item.id}/candidate-reply`, { action: 'RESCHEDULE', message: value || '希望协商改期' })
    ElMessage.success('改期申请已发送给企业 HR')
    await loadAll()
  }
}

const quickToTalentPool = (row) => {
  talentForm.value.resumeId = row.resumeId
  talentForm.value.followUpNote = `来自岗位【${row.jobTitle}】，当前阶段：${stageLabel(row.stage)}`
  activeTab.value = 'talentPool'
  ElMessage.info('已为你选中该候选人，补充标签后点“沉淀至人才库”即可')
}

const saveTalent = async () => {
  if (!talentForm.value.resumeId) {
    ElMessage.warning('请先选择候选人')
    return
  }
  await http.post('/talent-pool', talentForm.value)
  ElMessage.success('已沉淀至企业人才库')
  await loadAll()
}

onMounted(loadAll)
</script>
