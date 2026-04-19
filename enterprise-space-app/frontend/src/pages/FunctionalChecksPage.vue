<script setup>
import { onMounted, ref } from 'vue'
import { getFunctionalChecks } from '../api/system'
import { getTdsIntegrations } from '../api/catalog'

const report = ref({
  checkedAt: '',
  checks: [],
  gaps: [],
})
const integrations = ref([])

onMounted(async () => {
  report.value = await getFunctionalChecks()
  const integrationResponse = await getTdsIntegrations()
  integrations.value = integrationResponse.data
})
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Functional Review</div>
      <h2 class="hero-title">把功能复查结果直接放进产品里，方便团队共识和下一轮迭代</h2>
      <p class="hero-description">这一页展示当前应用已经完成的闭环、仍待接入的少量能力，以及最近一次复查日期。</p>
      <div class="hero-actions">
        <el-tag type="success" effect="plain">检查日期：{{ report.checkedAt || '待加载' }}</el-tag>
      </div>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">已验证能力</h3>
              <p class="panel-subtitle">这些条目对应当前已经具备或已做过运行态复查的能力。</p>
            </div>
          </div>
          <div class="timeline-list">
            <div v-for="item in report.checks" :key="item" class="timeline-item">
              <div class="item-title">{{ item }}</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">剩余缺口</h3>
              <p class="panel-subtitle">这里只保留通知和工作流两项后续增强。</p>
            </div>
          </div>
          <div class="gap-list">
            <div v-for="gap in report.gaps" :key="gap.capability" class="gap-item">
              <div class="item-title">{{ gap.capability }}</div>
              <div class="item-meta">{{ gap.layer }} · {{ gap.currentStatus }}</div>
              <div class="item-detail">{{ gap.recommendedAction }}</div>
            </div>
          </div>
        </div>
      </article>
    </section>

    <section class="table-card">
      <div class="panel-heading">
        <div>
          <h3 class="panel-title">最近集成记录</h3>
          <p class="panel-subtitle">用来确认审批通过后的资产是否已经成功写入 TDS 底座。</p>
        </div>
      </div>
      <el-table :data="integrations" stripe>
        <el-table-column prop="integrationCode" label="集成编码" min-width="130" />
        <el-table-column prop="assetCode" label="资产编码" min-width="130" />
        <el-table-column prop="integrationStatus" label="状态" width="160" />
        <el-table-column prop="integratedAssetId" label="底座资产 ID" min-width="180" />
        <el-table-column prop="updatedAt" label="时间" width="150" />
      </el-table>
    </section>
  </div>
</template>
