<script setup>
import { onMounted, ref } from 'vue'
import { getTenants } from '../api/tenant'
import { useSessionStore } from '../stores/session'

const sessionStore = useSessionStore()
const tenants = ref([])
const tenantContext = ref(null)

onMounted(async () => {
  const response = await getTenants()
  tenants.value = response.data
  tenantContext.value = response.tenant
  sessionStore.setTenantContext(response.tenant)
})
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Tenant Governance</div>
      <h2 class="hero-title">租户、组织、身份源和应用边界已经成为系统的内建约束</h2>
      <p class="hero-description">多租户不是未来扩展项，而是企业 0 到 1 建设可信数据空间平台时最先要建好的基础边界。</p>
      <div class="hero-actions">
        <el-tag effect="plain">当前上下文：{{ tenantContext?.tenantCode || sessionStore.tenantCode }}</el-tag>
        <el-tag type="success" effect="plain">令牌鉴权已接入</el-tag>
      </div>
    </section>

    <section class="table-card">
      <el-table :data="tenants" stripe>
        <el-table-column prop="tenantCode" label="租户编码" min-width="160" />
        <el-table-column prop="tenantName" label="租户名称" min-width="160" />
        <el-table-column prop="type" label="类型" width="120" />
        <el-table-column prop="identitySource" label="身份源" width="140" />
        <el-table-column prop="users" label="用户数" width="100" />
        <el-table-column prop="partnerOrganizations" label="伙伴组织数" width="120" />
        <el-table-column prop="activeApplications" label="应用数" width="100" />
        <el-table-column prop="status" label="状态" width="130" />
      </el-table>
    </section>
  </div>
</template>
