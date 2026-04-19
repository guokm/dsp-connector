<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { getAccessRequests, createAccessRequest } from '../api/access'
import { approveAsset, getAssetReviews, rejectAsset } from '../api/catalog'
import { useSessionStore } from '../stores/session'

const sessionStore = useSessionStore()
const requests = ref([])
const reviews = ref([])
const requestForm = reactive({
  assetName: '工业设备运行画像',
  applicant: '内部分析师',
  applicantOrg: sessionStore.tenantName,
  usagePurpose: '用于运营监测与试点分析',
})

async function refresh() {
  const requestResponse = await getAccessRequests()
  requests.value = requestResponse.data
  const reviewResponse = await getAssetReviews()
  reviews.value = reviewResponse.data
}

async function approve(row) {
  await approveAsset(row.assetCode, { reviewer: '平台运营', comment: '审批通过，准入到底座' })
  ElMessage.success(`已通过 ${row.assetCode}`)
  await refresh()
}

async function reject(row) {
  await rejectAsset(row.assetCode, { reviewer: '平台运营', comment: '资料需补充后重新提交' })
  ElMessage.warning(`已驳回 ${row.assetCode}`)
  await refresh()
}

async function submitAccessRequest() {
  requestForm.applicantOrg = sessionStore.tenantName
  const result = await createAccessRequest(requestForm)
  ElMessage.success(`已提交申请：${result.requestCode}`)
  await refresh()
}

onMounted(refresh)
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Approval Flow</div>
      <h2 class="hero-title">申请审批已经成为内外部协同门户的标准动作</h2>
      <p class="hero-description">不管是内部员工申请数据，还是外部伙伴发布资产，最后都应该进入清晰的审批和责任链。</p>
    </section>

    <section class="auth-layout">
      <article class="login-card">
        <div class="panel-heading">
          <div>
            <h3 class="panel-title">发起内部数据申请</h3>
            <p class="panel-subtitle">员工现在可以从门户直接发起数据消费申请。</p>
          </div>
        </div>
        <el-form :model="requestForm" label-position="top" class="login-grid">
          <el-form-item label="资产名称" class="full-span"><el-input v-model="requestForm.assetName" /></el-form-item>
          <el-form-item label="申请人"><el-input v-model="requestForm.applicant" /></el-form-item>
          <el-form-item label="所属组织"><el-input v-model="requestForm.applicantOrg" /></el-form-item>
          <el-form-item label="使用用途" class="full-span"><el-input v-model="requestForm.usagePurpose" type="textarea" :rows="3" /></el-form-item>
          <el-form-item class="full-span"><el-button type="primary" @click="submitAccessRequest">提交申请</el-button></el-form-item>
        </el-form>
      </article>

      <article class="login-card">
        <div class="panel-heading">
          <div>
            <h3 class="panel-title">待审批资产</h3>
            <p class="panel-subtitle">审批通过后系统会自动尝试接入 V1.0 底座。</p>
          </div>
        </div>
        <el-table :data="reviews" stripe>
          <el-table-column prop="assetCode" label="资产编码" min-width="130" />
          <el-table-column prop="assetName" label="资产名称" min-width="160" />
          <el-table-column prop="tenantCode" label="租户" min-width="120" />
          <el-table-column prop="approvalStatus" label="审批状态" width="130" />
          <el-table-column label="动作" width="150">
            <template #default="{ row }">
              <el-button type="primary" link @click="approve(row)">通过</el-button>
              <el-button type="danger" link @click="reject(row)">驳回</el-button>
            </template>
          </el-table-column>
        </el-table>
      </article>
    </section>

    <section class="table-card">
      <el-table :data="requests" stripe>
        <el-table-column prop="requestCode" label="申请单号" min-width="130" />
        <el-table-column prop="assetName" label="资产名称" min-width="160" />
        <el-table-column prop="applicant" label="申请人" width="110" />
        <el-table-column prop="applicantOrg" label="组织" min-width="130" />
        <el-table-column prop="approvalStatus" label="状态" width="130" />
        <el-table-column prop="nextAction" label="下一步" min-width="160" />
        <el-table-column prop="submittedAt" label="提交时间" width="150" />
      </el-table>
    </section>
  </div>
</template>
