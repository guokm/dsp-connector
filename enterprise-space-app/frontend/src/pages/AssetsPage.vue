<script setup>
import { onMounted, ref } from 'vue'
import { getAssets, getTdsIntegrations } from '../api/catalog'

const assets = ref([])
const integrations = ref([])

onMounted(async () => {
  const response = await getAssets()
  assets.value = response.data
  const integrationResponse = await getTdsIntegrations()
  integrations.value = integrationResponse.data
})
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Asset Catalog</div>
      <h2 class="hero-title">资产目录现在已经连上审批与 TDS 集成两条链</h2>
      <p class="hero-description">内部用户主要做查询与申请，外部伙伴主要做发布与维护。审批通过后的资产会写入 TDS 集成日志。</p>
    </section>

    <section class="table-card">
      <el-table :data="assets" stripe>
        <el-table-column prop="assetCode" label="资产编码" min-width="150" />
        <el-table-column prop="assetName" label="资产名称" min-width="180" />
        <el-table-column prop="ownerOrg" label="归属组织" min-width="150" />
        <el-table-column prop="assetType" label="类型" min-width="140" />
        <el-table-column prop="consumerScope" label="开放范围" min-width="150" />
        <el-table-column prop="deliveryMode" label="交付方式" width="120" />
        <el-table-column prop="publishStatus" label="发布状态" width="150" />
        <el-table-column prop="updatedAt" label="更新时间" width="140" />
      </el-table>
    </section>

    <section class="table-card">
      <div class="panel-heading">
        <div>
          <h3 class="panel-title">TDS 集成日志</h3>
          <p class="panel-subtitle">审批通过后会尝试调用 V1.0 底座管理口注册资产、策略和合同定义。</p>
        </div>
      </div>
      <el-table :data="integrations" stripe>
        <el-table-column prop="integrationCode" label="集成编码" min-width="130" />
        <el-table-column prop="assetCode" label="资产编码" min-width="130" />
        <el-table-column prop="integrationStatus" label="状态" width="170" />
        <el-table-column prop="integratedAssetId" label="底座资产 ID" min-width="180" />
        <el-table-column prop="integratedPolicyId" label="策略 ID" min-width="150" />
        <el-table-column prop="integratedContractId" label="合同定义 ID" min-width="180" />
        <el-table-column prop="updatedAt" label="更新时间" width="140" />
      </el-table>
    </section>
  </div>
</template>
