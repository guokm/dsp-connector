<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { acceptPartnerInvitation, getPartnerInvitations, getPartners, invitePartner } from '../api/partner'
import { useSessionStore } from '../stores/session'

const sessionStore = useSessionStore()
const partners = ref([])
const invitations = ref([])
const inviteForm = reactive({
  tenantCode: sessionStore.tenantCode,
  orgName: '新接入伙伴组织',
  contactName: '刘星河',
  contactEmail: 'partner@example.com',
  role: 'PARTNER_ADMIN',
})

async function refresh() {
  const partnerResponse = await getPartners()
  partners.value = partnerResponse.data
  const invitationResponse = await getPartnerInvitations()
  invitations.value = invitationResponse.data
}

async function submitInvitation() {
  inviteForm.tenantCode = sessionStore.tenantCode
  const result = await invitePartner(inviteForm)
  ElMessage.success(`已创建邀请：${result.invitationCode}`)
  await refresh()
}

async function acceptInvitation(row) {
  await acceptPartnerInvitation(row.invitationCode, { reviewer: '平台管理员', comment: '接受邀请并开通伙伴入驻' })
  ElMessage.success(`已接受邀请：${row.invitationCode}`)
  await refresh()
}

onMounted(refresh)
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Partner Portal</div>
      <h2 class="hero-title">外部伙伴现在可以受邀入驻、登录系统并在授权范围内发布资产</h2>
      <p class="hero-description">伙伴不是临时访客，而是正式的组织租户。平台需要管理伙伴组织、伙伴用户、可信身份状态和是否具备发布权限。</p>
    </section>

    <section class="auth-layout">
      <article class="login-card">
        <div class="panel-heading">
          <div>
            <h3 class="panel-title">发起伙伴邀请</h3>
            <p class="panel-subtitle">把“外部组织接入”从口头流程收敛成系统动作。</p>
          </div>
        </div>
        <el-form :model="inviteForm" label-position="top" class="login-grid">
          <el-form-item label="租户编码"><el-input v-model="inviteForm.tenantCode" /></el-form-item>
          <el-form-item label="角色"><el-input v-model="inviteForm.role" /></el-form-item>
          <el-form-item label="机构名称" class="full-span"><el-input v-model="inviteForm.orgName" /></el-form-item>
          <el-form-item label="联系人"><el-input v-model="inviteForm.contactName" /></el-form-item>
          <el-form-item label="联系邮箱"><el-input v-model="inviteForm.contactEmail" /></el-form-item>
          <el-form-item class="full-span"><el-button type="primary" @click="submitInvitation">创建邀请</el-button></el-form-item>
        </el-form>
      </article>

      <article class="login-card">
        <div class="panel-heading">
          <div>
            <h3 class="panel-title">伙伴邀请记录</h3>
            <p class="panel-subtitle">邀请确认后会同步生成伙伴组织信息。</p>
          </div>
        </div>
        <el-table :data="invitations" stripe>
          <el-table-column prop="invitationCode" label="邀请编码" min-width="130" />
          <el-table-column prop="orgName" label="机构名称" min-width="160" />
          <el-table-column prop="contactName" label="联系人" width="110" />
          <el-table-column prop="role" label="角色" width="150" />
          <el-table-column prop="invitationStatus" label="状态" width="120" />
          <el-table-column label="动作" width="120">
            <template #default="{ row }">
              <el-button v-if="row.invitationStatus === 'PENDING'" type="primary" link @click="acceptInvitation(row)">接受</el-button>
            </template>
          </el-table-column>
        </el-table>
      </article>
    </section>

    <section class="table-card">
      <el-table :data="partners" stripe>
        <el-table-column prop="orgCode" label="伙伴编码" min-width="140" />
        <el-table-column prop="orgName" label="伙伴机构" min-width="180" />
        <el-table-column prop="tenantCode" label="租户" min-width="130" />
        <el-table-column prop="onboardingStage" label="入驻阶段" min-width="140" />
        <el-table-column prop="trustedIdentityStatus" label="可信身份" width="130" />
        <el-table-column prop="canPublishAsset" label="可发布资产" width="110" />
        <el-table-column prop="activeUsers" label="激活用户" width="110" />
      </el-table>
    </section>
  </div>
</template>
