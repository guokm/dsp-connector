<script setup>
import { onMounted, ref } from 'vue'
import { getAuditEvents } from '../api/audit'

const auditEvents = ref([])
const tenantContext = ref(null)

onMounted(async () => {
  const response = await getAuditEvents()
  auditEvents.value = response.data
  tenantContext.value = response.tenant
})
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Audit Center</div>
      <h2 class="hero-title">关键身份、邀请、发布、审批和集成动作都已经可追溯</h2>
      <p class="hero-description">当前审计中心已经能按租户查看重要事件，帮助团队确认“谁在什么时候以什么结果做了什么”。</p>
      <div class="hero-actions">
        <el-tag effect="plain">租户：{{ tenantContext?.tenantCode || '待加载' }}</el-tag>
        <el-tag type="success" effect="plain">关键动作已留痕</el-tag>
      </div>
    </section>

    <section class="table-card">
      <el-table :data="auditEvents" stripe>
        <el-table-column prop="eventCode" label="事件编码" min-width="140" />
        <el-table-column prop="tenantCode" label="租户" min-width="120" />
        <el-table-column prop="actor" label="执行人" min-width="120" />
        <el-table-column prop="action" label="动作" min-width="180" />
        <el-table-column prop="targetType" label="对象类型" min-width="120" />
        <el-table-column prop="targetCode" label="对象编码" min-width="150" />
        <el-table-column prop="result" label="结果" width="110" />
        <el-table-column prop="eventTime" label="时间" min-width="160" />
      </el-table>
    </section>
  </div>
</template>
