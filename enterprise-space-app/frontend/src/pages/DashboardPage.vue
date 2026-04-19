<script setup>
import { onMounted, ref } from 'vue'
import { getOverview } from '../api/system'

const overview = ref({
  metrics: [],
  identityModes: [],
  portalScopes: [],
  gaps: [],
})

onMounted(async () => {
  overview.value = await getOverview()
})
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">0 到 1 的统一入口</div>
      <h2 class="hero-title">把可信数据空间底座升级成企业真的能用的身份与协同产品</h2>
      <p class="hero-description">
        新应用不替代底座，而是把“员工、外部伙伴、租户、资产发布、审批、审计、TDS 对接”统一收口成一个面向企业员工与伙伴的应用层。
      </p>
      <div class="hero-actions">
        <el-tag type="success" effect="plain">外部人员可登录并发布资产</el-tag>
        <el-tag effect="plain">发布默认进入审批流</el-tag>
        <el-tag effect="plain">审批通过后触发 TDS 集成</el-tag>
      </div>
    </section>

    <section class="metric-grid">
      <article v-for="item in overview.metrics" :key="item.key" class="metric-card">
        <div class="metric-label">{{ item.label }}</div>
        <div class="metric-value">{{ item.value }}</div>
        <div class="metric-caption">{{ item.caption }}</div>
      </article>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">统一身份模式</h3>
              <p class="panel-subtitle">支持协议建模、租户绑定和本地会话令牌。</p>
            </div>
          </div>
          <div class="tag-row">
            <span v-for="item in overview.identityModes" :key="item" class="soft-tag">{{ item }}</span>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">门户覆盖范围</h3>
              <p class="panel-subtitle">先把难用的底层接口收口成企业可理解的业务动作。</p>
            </div>
          </div>
          <div class="bullet-list">
            <div v-for="item in overview.portalScopes" :key="item" class="bullet-item">
              <div class="item-title">{{ item }}</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">当前剩余缺口</h3>
              <p class="panel-subtitle">本轮只保留通知和工作流两项后续增强，其他主链能力已落到代码。</p>
            </div>
          </div>
          <div class="gap-list">
            <div v-for="gap in overview.gaps" :key="gap.capability" class="gap-item">
              <div class="item-title">{{ gap.capability }}</div>
              <div class="item-meta">{{ gap.layer }} · {{ gap.currentStatus }}</div>
              <div class="item-detail">{{ gap.recommendedAction }}</div>
            </div>
          </div>
        </div>
      </article>
    </section>
  </div>
</template>
