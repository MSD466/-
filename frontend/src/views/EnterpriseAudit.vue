<template>
  <div>
    <el-card v-if="role === 'ENTERPRISE'" style="max-width:680px;">
      <template #header><span>企业资质认证提交</span></template>
      <el-form :model="profile" label-width="120px">
        <el-form-item label="企业全称"><el-input v-model="profile.companyName" /></el-form-item>
        <el-form-item label="统一社会信用代码"><el-input v-model="profile.creditCode" /></el-form-item>
        <el-form-item label="所属行业"><el-input v-model="profile.industry" /></el-form-item>
        <el-form-item label="企业规模"><el-input v-model="profile.scale" /></el-form-item>
        <el-form-item label="所在城市"><el-input v-model="profile.city" /></el-form-item>
        <el-form-item label="企业简介"><el-input v-model="profile.description" type="textarea" :rows="3" /></el-form-item>
        <el-form-item label="当前审核状态">
          <el-tag :type="profile.auditStatus === 'APPROVED' ? 'success' : 'warning'">{{ profile.auditStatus || '未提交' }}</el-tag>
        </el-form-item>
        <el-form-item>
          <el-button type="primary" @click="submitProfile">提交/更新企业资质</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card v-if="role === 'ADMIN'">
      <template #header><span>平台管理员 - 企业资质审核列表</span></template>
      <el-table :data="enterprises" border stripe>
        <el-table-column prop="companyName" label="企业全称" width="220" />
        <el-table-column prop="creditCode" label="统一社会信用代码" width="200" />
        <el-table-column prop="industry" label="行业" width="140" />
        <el-table-column prop="city" label="城市" width="90" />
        <el-table-column prop="auditStatus" label="审核状态" width="110" />
        <el-table-column prop="auditRemark" label="审核意见" />
        <el-table-column label="操作" width="160">
          <template #default="{ row }">
            <el-button type="success" link @click="audit(row.id, 'APPROVED')">通过</el-button>
            <el-button type="danger" link @click="audit(row.id, 'REJECTED')">驳回</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-card>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import http from '../api/http'
import { useUserStore } from '../stores/user'

const userStore = useUserStore()
const role = computed(() => userStore.role)
const profile = ref({ companyName: '', creditCode: '', industry: '', scale: '', city: '', description: '' })
const enterprises = ref([])

const loadData = async () => {
  if (role.value === 'ENTERPRISE') {
    const data = await http.get('/enterprises/my')
    if (data) profile.value = data
  } else if (role.value === 'ADMIN') {
    enterprises.value = await http.get('/enterprises')
  }
}

const submitProfile = async () => {
  await http.post('/enterprises/submit', profile.value)
  ElMessage.success('资质已提交')
  await loadData()
}

const audit = async (id, status) => {
  await http.post(`/enterprises/${id}/audit`, { auditStatus: status, auditRemark: status === 'APPROVED' ? '资质核验通过' : '资料不完整请补充' })
  ElMessage.success('审核完成')
  await loadData()
}

onMounted(loadData)
</script>
