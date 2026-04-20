<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  extractError,
  getIdentityIssuerStatus,
  issueIdentityCredential,
  listIdentityCredentials,
  listIdentityProfiles,
  revokeIdentityCredential,
  upsertIdentityProfile,
} from '../api/edc'

const loading = ref(false)
const savingProfile = ref(false)
const issuingCredential = ref(false)
const issuerStatus = ref(null)
const profiles = ref([])
const credentials = ref([])
const pageSize = 10
const profilePage = ref(1)
const credentialPage = ref(1)
const profileTotal = ref(0)
const credentialTotal = ref(0)
const profileDialogVisible = ref(false)
const credentialDialogVisible = ref(false)

const filters = ref({
  participantId: '',
  did: '',
  identityType: '',
  profileStatus: 'ACTIVE',
  credentialStatus: '',
})

const profileForm = ref(defaultProfileForm())
const credentialForm = ref(defaultCredentialForm())

function defaultProfileForm() {
  return {
    identityId: '',
    participantId: '',
    did: '',
    displayName: '',
    organizationId: '',
    organizationName: '',
    identityType: 'CONNECTOR',
    serviceEndpoint: '',
    issuerDid: '',
    status: 'ACTIVE',
    identityFieldsText: 'industry=finance\nmemberLevel=gold',
  }
}

function defaultCredentialForm() {
  return {
    credentialId: '',
    identityId: '',
    participantId: '',
    did: '',
    credentialType: 'TdsConnectorIdentityCredential',
    vcFormat: 'JSON_LD_VC',
    issuerDid: '',
    expirationDate: '',
    additionalClaimsText: '',
  }
}

function parseKeyValueText(raw) {
  if (!raw) return {}
  return `${raw}`
    .split(/\n+/g)
    .map((item) => item.trim())
    .filter(Boolean)
    .reduce((result, line) => {
      const separator = line.indexOf('=')
      if (separator <= 0) return result
      const key = line.slice(0, separator).trim()
      const value = line.slice(separator + 1).trim()
      if (!key || !value) return result
      result[key] = value
      return result
    }, {})
}

function toKeyValueText(value) {
  if (!value || typeof value !== 'object') return ''
  return Object.entries(value)
    .filter(([key, current]) => key && current != null && `${current}`.trim())
    .map(([key, current]) => `${key}=${current}`)
    .join('\n')
}

const readyProfiles = computed(() => profiles.value.filter((item) => item.status === 'ACTIVE').length)
const activeCredentials = computed(() => credentials.value.filter((item) => item.credentialStatus === 'ISSUED').length)

async function load() {
  loading.value = true
  const profileParams = {
    participantId: filters.value.participantId,
    did: filters.value.did,
    identityType: filters.value.identityType,
    status: filters.value.profileStatus,
    offset: (profilePage.value - 1) * pageSize,
    limit: pageSize,
  }
  const credentialParams = {
    participantId: filters.value.participantId,
    did: filters.value.did,
    credentialStatus: filters.value.credentialStatus,
    offset: (credentialPage.value - 1) * pageSize,
    limit: pageSize,
  }

  const [statusResult, profileResult, credentialResult] = await Promise.allSettled([
    getIdentityIssuerStatus(),
    listIdentityProfiles(profileParams),
    listIdentityCredentials(credentialParams),
  ])

  issuerStatus.value = statusResult.status === 'fulfilled' ? statusResult.value : null
  profiles.value = profileResult.status === 'fulfilled' ? profileResult.value.items || [] : []
  credentials.value = credentialResult.status === 'fulfilled' ? credentialResult.value.items || [] : []
  profileTotal.value = profileResult.status === 'fulfilled' ? Number(profileResult.value.total || 0) : 0
  credentialTotal.value = credentialResult.status === 'fulfilled' ? Number(credentialResult.value.total || 0) : 0

  if (statusResult.status === 'rejected') {
    ElMessage.error(`读取身份颁发状态失败: ${extractError(statusResult.reason)}`)
  }
  if (profileResult.status === 'rejected') {
    ElMessage.error(`读取身份主档失败: ${extractError(profileResult.reason)}`)
  }
  if (credentialResult.status === 'rejected') {
    ElMessage.error(`读取身份凭证失败: ${extractError(credentialResult.reason)}`)
  }
  loading.value = false
}

async function saveProfile() {
  if (!profileForm.value.identityId || (!profileForm.value.did && !profileForm.value.participantId)) {
    ElMessage.warning('identityId 以及 did 或 participantId 至少一项必填。')
    return
  }

  savingProfile.value = true
  try {
    await upsertIdentityProfile({
      identityId: profileForm.value.identityId,
      participantId: profileForm.value.participantId,
      did: profileForm.value.did,
      displayName: profileForm.value.displayName,
      organizationId: profileForm.value.organizationId,
      organizationName: profileForm.value.organizationName,
      identityType: profileForm.value.identityType,
      serviceEndpoint: profileForm.value.serviceEndpoint,
      issuerDid: profileForm.value.issuerDid,
      status: profileForm.value.status,
      identityFields: parseKeyValueText(profileForm.value.identityFieldsText),
    })
    ElMessage.success('身份主档已保存。')
    profileDialogVisible.value = false
    profileForm.value = defaultProfileForm()
    await load()
  } catch (error) {
    ElMessage.error(`保存身份主档失败: ${extractError(error)}`)
  } finally {
    savingProfile.value = false
  }
}

async function submitCredential() {
  if (!credentialForm.value.identityId && !credentialForm.value.did && !credentialForm.value.participantId) {
    ElMessage.warning('identityId、did、participantId 至少需要一项。')
    return
  }

  issuingCredential.value = true
  try {
    const result = await issueIdentityCredential({
      credentialId: credentialForm.value.credentialId,
      identityId: credentialForm.value.identityId,
      participantId: credentialForm.value.participantId,
      did: credentialForm.value.did,
      credentialType: credentialForm.value.credentialType,
      vcFormat: credentialForm.value.vcFormat,
      issuerDid: credentialForm.value.issuerDid,
      expirationDate: credentialForm.value.expirationDate,
      additionalClaims: parseKeyValueText(credentialForm.value.additionalClaimsText),
    })
    ElMessage.success(`身份凭证已签发：${result.credentialId || '-'}`)
    credentialDialogVisible.value = false
    credentialForm.value = defaultCredentialForm()
    await load()
  } catch (error) {
    ElMessage.error(`签发身份凭证失败: ${extractError(error)}`)
  } finally {
    issuingCredential.value = false
  }
}

function editProfile(row) {
  profileForm.value = {
    identityId: row.identityId || '',
    participantId: row.participantId || '',
    did: row.did || '',
    displayName: row.displayName || '',
    organizationId: row.organizationId || '',
    organizationName: row.organizationName || '',
    identityType: row.identityType || 'CONNECTOR',
    serviceEndpoint: row.serviceEndpoint || '',
    issuerDid: row.issuerDid || '',
    status: row.status || 'ACTIVE',
    identityFieldsText: toKeyValueText(row.identityFields),
  }
  profileDialogVisible.value = true
}

function openCredentialDialog(row = null) {
  credentialForm.value = {
    ...defaultCredentialForm(),
    identityId: row?.identityId || '',
    participantId: row?.participantId || '',
    did: row?.did || '',
    issuerDid: issuerStatus.value?.issuerDid || '',
  }
  credentialDialogVisible.value = true
}

async function revokeCredentialRow(row) {
  try {
    await ElMessageBox.confirm(
      `确认撤销身份凭证 ${row.credentialId} 吗？`,
      '撤销凭证',
      { type: 'warning' },
    )
    await revokeIdentityCredential(row.credentialId, { reason: 'console-revoke' })
    ElMessage.success('身份凭证已撤销。')
    await load()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(`撤销身份凭证失败: ${extractError(error)}`)
    }
  }
}

function profileTagType(status) {
  if (status === 'ACTIVE') return 'success'
  if (status === 'DISABLED') return 'warning'
  if (status === 'REVOKED') return 'danger'
  return 'info'
}

function credentialTagType(status) {
  if (status === 'ISSUED') return 'success'
  if (status === 'REVOKED') return 'danger'
  if (status === 'EXPIRED') return 'warning'
  return 'info'
}

function handleProfilePageChange(page) {
  profilePage.value = page
  load()
}

function handleCredentialPageChange(page) {
  credentialPage.value = page
  load()
}

function search() {
  profilePage.value = 1
  credentialPage.value = 1
  load()
}

onMounted(load)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Identity Issuer</span>
      <h2 class="page-title">把 DID、身份字段和 VC 签发收口到统一身份颁发工作台</h2>
      <p class="page-description">
        这里维护的是“可信身份主档 + 身份字段 + 可撤销凭证”。像 `industry`、`memberLevel`、`organizationId`
        这类准入条件，不再散落在 DID 字符串里，而是由身份颁发模块统一签发和治理。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="profileDialogVisible = true">新增身份主档</el-button>
        <el-button type="success" plain @click="openCredentialDialog()">签发凭证</el-button>
        <el-button plain @click="load">刷新数据</el-button>
      </div>
    </section>

    <section class="panel-grid" v-loading="loading">
      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">发行者状态</h3>
              <p class="panel-subtitle">先确认 issuer DID、VC 格式和可信凭证类型，再配置策略和对端互联。</p>
            </div>
          </div>
          <div class="chip-list">
            <span class="chip">Issuer DID: {{ issuerStatus?.issuerDid || '-' }}</span>
            <span class="chip">协议模式: {{ issuerStatus?.protocolMode || '-' }}</span>
            <span class="chip">身份来源: {{ issuerStatus?.chainSourceMode || 'SERVICE' }}</span>
            <span class="chip">上链开关: {{ issuerStatus?.anchorOnChain ? '已开启' : '关闭' }}</span>
            <span class="chip">链状态: {{ issuerStatus?.chainReady ? 'READY' : (issuerStatus?.chainEnabled ? 'NOT_READY' : 'DISABLED') }}</span>
            <span class="chip">主档数: {{ profileTotal }}</span>
            <span class="chip">活跃主档: {{ readyProfiles }}</span>
            <span class="chip">活跃凭证: {{ activeCredentials }}</span>
          </div>
          <div class="form-tip">
            {{ issuerStatus?.message || '当前还没有读取到身份颁发状态。' }}
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="toolbar-actions">
            <el-input v-model="filters.participantId" placeholder="按 participantId 过滤，例如 tds-provider-participant" />
            <el-input v-model="filters.did" placeholder="按 DID 过滤，例如 did:tds:provider-node" />
            <el-input v-model="filters.identityType" placeholder="按身份类型过滤，例如 CONNECTOR" />
            <el-select v-model="filters.profileStatus" placeholder="主档状态" clearable>
              <el-option label="ACTIVE" value="ACTIVE" />
              <el-option label="DISABLED" value="DISABLED" />
              <el-option label="REVOKED" value="REVOKED" />
            </el-select>
            <el-select v-model="filters.credentialStatus" placeholder="凭证状态" clearable>
              <el-option label="ISSUED" value="ISSUED" />
              <el-option label="REVOKED" value="REVOKED" />
              <el-option label="EXPIRED" value="EXPIRED" />
            </el-select>
            <el-button type="primary" @click="search">查询</el-button>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">身份主档</h3>
              <p class="panel-subtitle">一个主档代表一个可治理身份，里面承载 participantId、DID、组织属性和身份字段。</p>
            </div>
          </div>
          <el-table :data="profiles" stripe>
            <el-table-column prop="identityId" label="身份 ID" min-width="160" show-overflow-tooltip />
            <el-table-column prop="displayName" label="显示名称" min-width="160" show-overflow-tooltip />
            <el-table-column prop="participantId" label="Participant" min-width="180" show-overflow-tooltip />
            <el-table-column prop="did" label="DID" min-width="200" show-overflow-tooltip />
            <el-table-column prop="organizationName" label="组织" min-width="160" show-overflow-tooltip />
            <el-table-column prop="identityType" label="身份类型" width="120" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="profileTagType(row.status)">{{ row.status || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="身份字段" min-width="220" show-overflow-tooltip>
              <template #default="{ row }">{{ toKeyValueText(row.identityFields) || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="160">
              <template #default="{ row }">
                <el-button type="primary" link @click="editProfile(row)">编辑</el-button>
                <el-button type="success" link @click="openCredentialDialog(row)">签发凭证</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!profiles.length" description="还没有身份主档。先创建 Connector 或用户身份。" />
          <div style="display:flex; justify-content:flex-end; margin-top:16px;">
            <el-pagination
              :current-page="profilePage"
              :page-size="pageSize"
              layout="total, prev, pager, next"
              :total="profileTotal"
              @current-change="handleProfilePageChange"
            />
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">身份凭证</h3>
              <p class="panel-subtitle">这里展示已签发 VC 的状态、类型、摘要和撤销信息，便于策略调试和信任链核对。</p>
            </div>
          </div>
          <el-table :data="credentials" stripe>
            <el-table-column prop="credentialId" label="凭证 ID" min-width="160" show-overflow-tooltip />
            <el-table-column prop="identityId" label="身份 ID" min-width="160" show-overflow-tooltip />
            <el-table-column prop="participantId" label="Participant" min-width="180" show-overflow-tooltip />
            <el-table-column prop="did" label="DID" min-width="200" show-overflow-tooltip />
            <el-table-column prop="credentialType" label="凭证类型" min-width="200" show-overflow-tooltip />
            <el-table-column prop="vcFormat" label="格式" width="120" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="credentialTagType(row.credentialStatus)">{{ row.credentialStatus || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="credentialHash" label="凭证摘要" min-width="180" show-overflow-tooltip />
            <el-table-column prop="issuedAt" label="签发时间" min-width="180" show-overflow-tooltip />
            <el-table-column label="操作" width="120">
              <template #default="{ row }">
                <el-button
                  v-if="row.credentialStatus === 'ISSUED'"
                  type="danger"
                  link
                  @click="revokeCredentialRow(row)"
                >
                  撤销
                </el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!credentials.length" description="还没有身份凭证。签发后才能做更严格的身份校验。" />
          <div style="display:flex; justify-content:flex-end; margin-top:16px;">
            <el-pagination
              :current-page="credentialPage"
              :page-size="pageSize"
              layout="total, prev, pager, next"
              :total="credentialTotal"
              @current-change="handleCredentialPageChange"
            />
          </div>
        </div>
      </article>
    </section>

    <el-dialog v-model="profileDialogVisible" title="身份主档" width="720px">
      <el-form :model="profileForm" label-width="120px">
        <el-form-item label="身份 ID"><el-input v-model="profileForm.identityId" /></el-form-item>
        <el-form-item label="Participant"><el-input v-model="profileForm.participantId" /></el-form-item>
        <el-form-item label="DID"><el-input v-model="profileForm.did" /></el-form-item>
        <el-form-item label="显示名称"><el-input v-model="profileForm.displayName" /></el-form-item>
        <el-form-item label="组织 ID"><el-input v-model="profileForm.organizationId" /></el-form-item>
        <el-form-item label="组织名称"><el-input v-model="profileForm.organizationName" /></el-form-item>
        <el-form-item label="身份类型"><el-input v-model="profileForm.identityType" /></el-form-item>
        <el-form-item label="协议入口"><el-input v-model="profileForm.serviceEndpoint" /></el-form-item>
        <el-form-item label="签发者 DID"><el-input v-model="profileForm.issuerDid" /></el-form-item>
        <el-form-item label="状态"><el-input v-model="profileForm.status" /></el-form-item>
        <el-form-item label="身份字段">
          <el-input
            v-model="profileForm.identityFieldsText"
            type="textarea"
            :rows="5"
            placeholder="industry=finance&#10;memberLevel=gold&#10;region=cn-east"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="profileDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="savingProfile" @click="saveProfile">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="credentialDialogVisible" title="签发身份凭证" width="720px">
      <el-form :model="credentialForm" label-width="120px">
        <el-form-item label="凭证 ID"><el-input v-model="credentialForm.credentialId" /></el-form-item>
        <el-form-item label="身份 ID"><el-input v-model="credentialForm.identityId" /></el-form-item>
        <el-form-item label="Participant"><el-input v-model="credentialForm.participantId" /></el-form-item>
        <el-form-item label="DID"><el-input v-model="credentialForm.did" /></el-form-item>
        <el-form-item label="凭证类型"><el-input v-model="credentialForm.credentialType" /></el-form-item>
        <el-form-item label="VC 格式"><el-input v-model="credentialForm.vcFormat" /></el-form-item>
        <el-form-item label="签发者 DID"><el-input v-model="credentialForm.issuerDid" /></el-form-item>
        <el-form-item label="过期时间"><el-input v-model="credentialForm.expirationDate" placeholder="2027-12-31T23:59:59Z" /></el-form-item>
        <el-form-item label="附加声明">
          <el-input
            v-model="credentialForm.additionalClaimsText"
            type="textarea"
            :rows="5"
            placeholder="memberLevel=gold&#10;riskGrade=A"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="credentialDialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="issuingCredential" @click="submitCredential">签发</el-button>
      </template>
    </el-dialog>
  </div>
</template>
