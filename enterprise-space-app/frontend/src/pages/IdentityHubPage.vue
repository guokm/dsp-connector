<script setup>
import { onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { getIdentityProviders, getIdentityStatus, login, saveIdentityProvider } from '../api/identity'
import { useSessionStore } from '../stores/session'

const router = useRouter()
const sessionStore = useSessionStore()
const loginForm = reactive({
  username: 'partner.publisher',
  password: 'mock-password',
  tenantCode: 'tenant-partner-a',
  providerCode: 'tenant-partner-a-local',
})
const providerForm = reactive({
  providerCode: 'tenant-hq-oauth2-gateway',
  providerName: '总部 OAuth2 网关',
  protocolType: 'OAuth2',
  tenantCode: 'tenant-hq',
  issuerUri: 'https://iam.example.com/oauth2',
  clientId: 'enterprise-space-hq',
  authorizePath: '/authorize',
  userMappingRule: 'jobNo->tenant',
  status: 'ACTIVE',
})

const providers = ref([])
const status = ref(null)
const loginResult = ref(null)
const loading = ref(false)

async function refresh() {
  providers.value = await getIdentityProviders()
  status.value = await getIdentityStatus()
}

async function submitLogin() {
  loading.value = true
  try {
    loginResult.value = await login(loginForm)
    sessionStore.setLoginSession(loginResult.value)
    ElMessage.success(`已切换到 ${loginResult.value.tenantCode} / ${loginResult.value.identityType}`)
    router.push(loginResult.value.landingPage)
  } finally {
    loading.value = false
  }
}

async function submitProvider() {
  await saveIdentityProvider(providerForm)
  ElMessage.success(`已保存身份源：${providerForm.providerCode}`)
  await refresh()
}

onMounted(refresh)
</script>

<template>
  <div class="view-shell">
    <section class="hero-card">
      <div class="hero-kicker">Identity Hub</div>
      <h2 class="hero-title">统一身份中心现在已经具备协议配置、会话令牌和租户角色校验</h2>
      <p class="hero-description">
        这一层负责协议配置、成员关系、登录会话和租户权限。真正的数据空间主体身份仍由 V1.0 底座承担。
      </p>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">统一登录检查</h3>
              <p class="panel-subtitle">默认用外部伙伴发布者账号验证“外部人员可登录并进入资产发布页”。</p>
            </div>
          </div>
          <el-form :model="loginForm" label-position="top" class="login-grid">
            <el-form-item label="用户名" class="full-span">
              <el-input v-model="loginForm.username" />
            </el-form-item>
            <el-form-item label="密码">
              <el-input v-model="loginForm.password" type="password" show-password />
            </el-form-item>
            <el-form-item label="租户编码">
              <el-input v-model="loginForm.tenantCode" />
            </el-form-item>
            <el-form-item label="身份源编码" class="full-span">
              <el-input v-model="loginForm.providerCode" />
            </el-form-item>
            <el-form-item class="full-span">
              <el-button type="primary" :loading="loading" @click="submitLogin">执行登录检查</el-button>
            </el-form-item>
          </el-form>

          <div v-if="loginResult" class="result-box">
            <div class="split-grid">
              <div class="split-row"><span class="split-label">身份类型</span><strong>{{ loginResult.identityType }}</strong></div>
              <div class="split-row"><span class="split-label">租户</span><strong>{{ loginResult.tenantCode }}</strong></div>
              <div class="split-row"><span class="split-label">身份源</span><strong>{{ loginResult.providerCode }}</strong></div>
              <div class="split-row"><span class="split-label">角色</span><strong>{{ loginResult.roles.join(' / ') }}</strong></div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">新增身份源配置</h3>
              <p class="panel-subtitle">用统一入口维护租户对应的 SSO/OAuth2/OIDC/LDAP 配置。</p>
            </div>
          </div>
          <el-form :model="providerForm" label-position="top" class="login-grid">
            <el-form-item label="编码"><el-input v-model="providerForm.providerCode" /></el-form-item>
            <el-form-item label="协议"><el-input v-model="providerForm.protocolType" /></el-form-item>
            <el-form-item label="名称" class="full-span"><el-input v-model="providerForm.providerName" /></el-form-item>
            <el-form-item label="租户"><el-input v-model="providerForm.tenantCode" /></el-form-item>
            <el-form-item label="Client Id"><el-input v-model="providerForm.clientId" /></el-form-item>
            <el-form-item label="Issuer" class="full-span"><el-input v-model="providerForm.issuerUri" /></el-form-item>
            <el-form-item label="Authorize Path"><el-input v-model="providerForm.authorizePath" /></el-form-item>
            <el-form-item label="映射规则"><el-input v-model="providerForm.userMappingRule" /></el-form-item>
            <el-form-item class="full-span">
              <el-button type="primary" plain @click="submitProvider">保存身份源</el-button>
            </el-form-item>
          </el-form>
        </div>
      </article>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">身份中心状态</h3>
              <p class="panel-subtitle">用来确认当前会话、身份源数量和协议覆盖情况。</p>
            </div>
          </div>
          <div class="bullet-list">
            <div class="bullet-item"><div class="item-title">协议覆盖</div><div class="item-detail">{{ status?.supportedProtocols?.join(' / ') }}</div></div>
            <div class="bullet-item"><div class="item-title">已配置身份源</div><div class="item-detail">{{ status?.providerCount || 0 }}</div></div>
            <div class="bullet-item"><div class="item-title">当前会话数</div><div class="item-detail">{{ status?.activeSessionCount || 0 }}</div></div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="6">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">已配置身份源</h3>
              <p class="panel-subtitle">每个租户可以绑定不同协议和映射策略。</p>
            </div>
          </div>
          <div class="gap-list">
            <div v-for="provider in providers" :key="provider.providerCode" class="gap-item">
              <div class="item-title">{{ provider.providerName }}</div>
              <div class="item-meta">{{ provider.protocolType }} · {{ provider.tenantCode }}</div>
              <div class="item-detail">{{ provider.providerCode }} · {{ provider.userMappingRule }}</div>
            </div>
          </div>
        </div>
      </article>
    </section>
  </div>
</template>
