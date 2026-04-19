<script setup>
import { reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { publishAsset } from '../api/catalog'
import { useSessionStore } from '../stores/session'

const sessionStore = useSessionStore()
const form = reactive({
  assetName: '伙伴履约评估主题集',
  ownerOrg: '星河数据服务商',
  ownerType: 'PARTNER',
  tenantCode: sessionStore.tenantCode,
  deliveryMode: 'API',
  consumerScope: '指定合作方',
  description: '用于联合运营分析和履约评估。',
})

const result = ref(null)
const loading = ref(false)

async function submitPublish() {
  loading.value = true
  try {
    form.tenantCode = sessionStore.tenantCode
    result.value = await publishAsset(form)
    ElMessage.success(`已创建草稿：${result.value.assetCode}`)
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Publish Center</div>
      <h2 class="hero-title">外部资产发布先进入产品化审批流，再由系统代为接入底座</h2>
      <p class="hero-description">伙伴不需要直接面对底座管理 API，应用层会把发布动作建模为建档、审批、集成三步。</p>
    </section>

    <section class="auth-layout">
      <article class="login-card">
        <div class="panel-heading">
          <div>
            <h3 class="panel-title">资产发布表单</h3>
            <p class="panel-subtitle">当前已经支持审批通过后自动触发 TDS 管理口集成。</p>
          </div>
        </div>
        <el-form :model="form" label-position="top" class="login-grid">
          <el-form-item label="资产名称" class="full-span"><el-input v-model="form.assetName" /></el-form-item>
          <el-form-item label="归属组织"><el-input v-model="form.ownerOrg" /></el-form-item>
          <el-form-item label="归属类型"><el-input v-model="form.ownerType" /></el-form-item>
          <el-form-item label="租户编码"><el-input v-model="form.tenantCode" /></el-form-item>
          <el-form-item label="交付方式"><el-input v-model="form.deliveryMode" /></el-form-item>
          <el-form-item label="开放范围" class="full-span"><el-input v-model="form.consumerScope" /></el-form-item>
          <el-form-item label="说明" class="full-span"><el-input v-model="form.description" type="textarea" :rows="4" /></el-form-item>
          <el-form-item class="full-span"><el-button type="primary" :loading="loading" @click="submitPublish">提交发布</el-button></el-form-item>
        </el-form>

        <div v-if="result" class="result-box">
          <div class="split-grid">
            <div class="split-row"><span class="split-label">资产编码</span><strong>{{ result.assetCode }}</strong></div>
            <div class="split-row"><span class="split-label">发布状态</span><strong>{{ result.publishStatus }}</strong></div>
            <div class="split-row"><span class="split-label">审批状态</span><strong>{{ result.approvalStatus }}</strong></div>
            <div class="split-row"><span class="split-label">集成状态</span><strong>{{ result.integrationStatus }}</strong></div>
          </div>
        </div>
      </article>
    </section>
  </div>
</template>
