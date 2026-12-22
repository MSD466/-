<template>
  <div class="tools">
    <slot />
    <span class="count">共 {{ count }} 条</span>
    <el-button v-if="selected.length" text @click="$emit('clear')">清空选择</el-button>
    <div class="actions">
    <el-tooltip content="勾选 2 至 4 条记录进行横向对比" :disabled="ready">
      <span><el-button type="primary" plain :disabled="!ready" @click="open = true">
        {{ title }}（{{ selected.length }}/4）
      </el-button></span>
    </el-tooltip>
    <slot name="afterCompare" />
    </div>
  </div>
  <el-dialog v-model="open" :title="title" width="min(960px, 94vw)" append-to-body>
    <div class="scroll">
      <table>
        <thead><tr><th>对比项</th><th v-for="row in selected" :key="row.id">{{ heading(row) }}</th></tr></thead>
        <tbody>
          <tr v-for="[label, value] in fields" :key="label">
            <th scope="row">{{ label }}</th>
            <td v-for="row in selected" :key="row.id">{{ value(row) ?? '—' }}</td>
          </tr>
          <tr v-if="$slots.action"><th>操作</th>
            <td v-for="row in selected" :key="row.id"><slot name="action" :row="row" /></td>
          </tr>
        </tbody>
      </table>
    </div>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
const props = defineProps({ selected: Array, fields: Array, title: String, heading: Function, count: Number })
defineEmits(['clear'])
const open = ref(false)
const ready = computed(() => props.selected.length >= 2 && props.selected.length <= 4)
watch(ready, valid => { if (!valid) open.value = false })
</script>

<style scoped>
.tools { display:flex; align-items:center; gap:12px; flex-wrap:wrap; margin-bottom:16px; }
.actions { display:flex; align-items:center; gap:8px; }
.count { margin-left:auto; color:#64748b; font-size:14px; }
.scroll { overflow:auto; }
table { border-collapse:collapse; width:100%; text-align:left; line-height:1.65; }
td, th { padding:12px; border-bottom:1px solid #e2e8f0; vertical-align:top; }
td { min-width:155px; overflow-wrap:anywhere; }
th { background:#f5f8fc; color:#334155; }
th:first-child { width:110px; white-space:nowrap; }
thead th { color:#075985; background:#eaf6ff; }
</style>
