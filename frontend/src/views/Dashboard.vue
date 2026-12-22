<template>
  <div>
    <el-row :gutter="16" style="margin-bottom:16px;">
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="已解析简历总数" :value="overview.totalResumes || 0" />
          <div style="font-size:12px;color:#64748b;margin-top:6px;">人工校对完成率：{{ overview.proofreadRate || 0 }}%</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="在招审核通过岗位" :value="overview.openJobs || 0" />
          <div style="font-size:12px;color:#64748b;margin-top:6px;">支持多维岗位画像与AI防骗预检</div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="人工反馈匹配准确率" :value="overview.matchMetrics?.accuracyRate || 0" suffix="%" />
          <div style="font-size:12px;color:#64748b;margin-top:6px;">
            已反馈 {{ overview.matchMetrics?.ratedMatches || 0 }} / {{ overview.matchMetrics?.totalMatches || 0 }} 条
          </div>
        </el-card>
      </el-col>
      <el-col :span="6">
        <el-card shadow="hover">
          <el-statistic title="校准平均绝对误差 (MAE)" :value="Number(overview.matchMetrics?.mae || 0)" :precision="2" />
          <div style="margin-top:8px;">
            <el-button type="primary" size="small" @click="exportCsv">导出匹配评测报表 (CSV)</el-button>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :span="14">
        <el-card>
          <template #header><span>招聘筛选漏斗分析（投递 → 初筛 → 面试 → 录用）</span></template>
          <div ref="funnelRef" style="height:360px;"></div>
        </el-card>
      </el-col>
      <el-col :span="10">
        <el-card>
          <template #header><span>人岗匹配人工反馈校准分布</span></template>
          <div ref="feedbackRef" style="height:360px;"></div>
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import * as echarts from 'echarts'
import http from '../api/http'

const overview = ref({})
const funnelRef = ref(null)
const feedbackRef = ref(null)

const loadData = async () => {
  overview.value = await http.get('/analytics/overview')
  renderCharts()
}

const renderCharts = () => {
  const f = overview.value.funnel || {}
  const funnelChart = echarts.init(funnelRef.value)
  funnelChart.setOption({
    tooltip: { trigger: 'item', formatter: '{b}: {c} 人' },
    series: [{
      type: 'funnel',
      left: '10%',
      width: '80%',
      label: { position: 'inside', formatter: '{b} ({c})' },
      data: [
        { value: f.APPLIED || 0, name: '已投递 (APPLIED)' },
        { value: f.SCREENED || 0, name: '初筛通过 (SCREENED)' },
        { value: f.INTERVIEW || 0, name: '面试中 (INTERVIEW)' },
        { value: f.OFFER || 0, name: '已录用 (OFFER)' },
        { value: f.REJECTED || 0, name: '已淘汰 (REJECTED)' }
      ]
    }]
  })

  const m = overview.value.matchMetrics || {}
  const fbChart = echarts.init(feedbackRef.value)
  fbChart.setOption({
    tooltip: { trigger: 'item' },
    legend: { bottom: 0 },
    series: [{
      type: 'pie',
      radius: ['42%', '70%'],
      data: [
        { value: m.accurateMatches || 0, name: '评分准确' },
        { value: m.overestimatedMatches || 0, name: '系统高估' },
        { value: m.underestimatedMatches || 0, name: '系统低估' },
        { value: Math.max(0, (m.totalMatches || 0) - (m.ratedMatches || 0)), name: '待人工反馈' }
      ]
    }]
  })
}

const exportCsv = () => {
  const token = localStorage.getItem('token')
  fetch('/api/analytics/export/matches.csv', { headers: { Authorization: `Bearer ${token}` } })
    .then((r) => r.blob())
    .then((blob) => {
      const url = URL.createObjectURL(blob)
      const a = document.createElement('a')
      a.href = url
      a.download = 'match_report.csv'
      a.click()
      URL.revokeObjectURL(url)
    })
}

onMounted(loadData)
</script>
