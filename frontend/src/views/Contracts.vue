<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  buildContractDefinitionPayload,
  buildPolicyDefinitionPayload,
  createContractDef,
  createPolicy,
  extractError,
  fetchCatalog,
  getContractDefinitionTemplate,
  getNegotiation,
  getPolicyTemplate,
  initiateNegotiation,
  listContractDefs,
  listNegotiations,
  listPolicies,
} from '../api/edc'

const activeTab = ref('policy')
const loading = ref(false)
const policies = ref([])
const contractDefinitions = ref([])
const negotiations = ref([])
const detailVisible = ref(false)
const detailData = ref(null)

const catalogLoading = ref(false)
const catalogItems = ref([])
const selectedCatalogId = ref('')

const policyForm = ref({
  id: 'policy-purpose-region',
  purpose: '',
  region: '',
  consumerDid: '',
  validFrom: '',
  validUntil: '',
})

const contractForm = ref({
  id: 'contractdef-customer-risk',
  accessPolicyId: 'policy-purpose-region',
  contractPolicyId: 'policy-purpose-region',
  assetId: '',
})

const negotiationForm = ref({
  counterPartyAddress: 'http://localhost:8181/api/dsp',
})

const serverPolicyTemplate = ref(null)
const serverContractTemplate = ref(null)

const policyPreview = computed(() => buildPolicyDefinitionPayload(policyForm.value))
const contractPreview = computed(() => buildContractDefinitionPayload(contractForm.value))
const selectedCatalogItem = computed(() => catalogItems.value.find((item) => item['@id'] === selectedCatalogId.value) || null)

function policyPermissionCount(policy) {
  const root = policy.policy || policy['edc:policy'] || {}
  const permissions = root['odrl:permission'] || []
  return Array.isArray(permissions) ? permissions.length : 1
}

function offerPolicies(offer) {
  const policy = offer?.['odrl:hasPolicy'] || offer?.hasPolicy || []
  return Array.isArray(policy) ? policy : [policy]
}

function offerName(offer) {
  return offer?.['edc:properties']?.name || offer?.properties?.name || offer?.['@id'] || '未命名资产'
}

async function load() {
  loading.value = true
  const [policyResult, contractResult, negotiationResult] = await Promise.allSettled([
    listPolicies(0, 100),
    listContractDefs(0, 100),
    listNegotiations(0, 100),
  ])

  policies.value = policyResult.status === 'fulfilled' ? policyResult.value : []
  contractDefinitions.value = contractResult.status === 'fulfilled' ? contractResult.value : []
  negotiations.value = negotiationResult.status === 'fulfilled' ? negotiationResult.value : []
  loading.value = false
}

async function loadTemplates() {
  try {
    const [policyTemplate, contractTemplate] = await Promise.all([
      getPolicyTemplate(policyForm.value),
      getContractDefinitionTemplate({
        definitionId: contractForm.value.id,
        accessPolicyId: contractForm.value.accessPolicyId,
        contractPolicyId: contractForm.value.contractPolicyId,
        assetId: contractForm.value.assetId,
      }),
    ])
    serverPolicyTemplate.value = policyTemplate
    serverContractTemplate.value = contractTemplate
  } catch (error) {
    ElMessage.error(`模板生成失败: ${extractError(error)}`)
  }
}

async function createPolicyDefinition() {
  if (!policyForm.value.id) {
    ElMessage.warning('策略 ID 必填。')
    return
  }

  try {
    await createPolicy(policyPreview.value)
    ElMessage.success('Policy Definition 已创建。')
    await load()
    await loadTemplates()
  } catch (error) {
    ElMessage.error(`创建策略失败: ${extractError(error)}`)
  }
}

async function createContractDefinition() {
  if (!contractForm.value.id || !contractForm.value.assetId) {
    ElMessage.warning('合同定义 ID 和资产 ID 必填。')
    return
  }

  try {
    await createContractDef(contractPreview.value)
    ElMessage.success('Contract Definition 已创建。')
    await load()
    await loadTemplates()
  } catch (error) {
    ElMessage.error(`创建合同定义失败: ${extractError(error)}`)
  }
}

async function loadCatalog() {
  if (!negotiationForm.value.counterPartyAddress) {
    ElMessage.warning('请先填写 Provider DSP 地址。')
    return
  }

  catalogLoading.value = true
  selectedCatalogId.value = ''
  try {
    const catalog = await fetchCatalog(negotiationForm.value.counterPartyAddress)
    const datasets = catalog['dcat:dataset'] || catalog.dataset || []
    catalogItems.value = Array.isArray(datasets) ? datasets : [datasets]
  } catch (error) {
    catalogItems.value = []
    ElMessage.error(`拉取目录失败: ${extractError(error)}`)
  } finally {
    catalogLoading.value = false
  }
}

async function startNegotiation() {
  const offer = selectedCatalogItem.value
  if (!offer) {
    ElMessage.warning('请先从目录中选择一个资产。')
    return
  }

  const [firstPolicy] = offerPolicies(offer)
  const permissions = firstPolicy?.['odrl:permission']
  const normalizedPermissions = Array.isArray(permissions) ? permissions : permissions ? [permissions] : []
  const policyId = firstPolicy?.['@id'] || offer['@id']

  try {
    await initiateNegotiation(negotiationForm.value.counterPartyAddress, policyId, normalizedPermissions)
    ElMessage.success('谈判请求已发出，请稍后刷新状态。')
    await load()
  } catch (error) {
    ElMessage.error(`发起谈判失败: ${extractError(error)}`)
  }
}

async function showNegotiationDetail(id) {
  try {
    detailData.value = await getNegotiation(id)
    detailVisible.value = true
  } catch (error) {
    ElMessage.error(`获取详情失败: ${extractError(error)}`)
  }
}

function negotiationStateType(state) {
  const mapping = {
    FINALIZED: 'success',
    AGREED: 'success',
    REQUESTED: 'primary',
    OFFERED: 'primary',
    VERIFIED: 'warning',
    TERMINATED: 'danger',
    ERROR: 'danger',
  }
  return mapping[state] || 'info'
}

onMounted(async () => {
  await load()
  await loadTemplates()
})
</script>

<template>
  <div class="view-shell" v-loading="loading">
    <section class="page-banner">
      <span class="page-kicker">Policy & Contract</span>
      <h2 class="page-title">把“谁能拿、拿什么、什么时候拿”写成可执行治理对象</h2>
      <p class="page-description">
        生产环境里，资产只是原料，真正决定交换边界的是 Policy Definition 和 Contract Definition。这里同时保留模板生成方法、实际创建入口和谈判触发入口，方便业务团队按标准流程操作。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="loadTemplates">刷新模板预览</el-button>
        <el-button plain @click="load">刷新管理数据</el-button>
      </div>
    </section>

    <section class="panel-card" data-span="12">
      <div class="panel-inner">
        <el-tabs v-model="activeTab">
          <el-tab-pane label="策略定义" name="policy">
            <div class="panel-grid">
              <article class="panel-card" data-span="6">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">创建 Policy Definition</h3>
                      <p class="panel-subtitle">这里预留的是生产可用的基础约束位，后续可以继续扩展更多 ODRL 条件。</p>
                    </div>
                  </div>
                  <el-form :model="policyForm" label-width="130px">
                    <el-form-item label="策略 ID">
                      <el-input v-model="policyForm.id" placeholder="policy-purpose-region" />
                    </el-form-item>
                    <el-form-item label="使用目的">
                      <el-input v-model="policyForm.purpose" placeholder="risk-control / operation-analysis" />
                    </el-form-item>
                    <el-form-item label="区域约束">
                      <el-input v-model="policyForm.region" placeholder="cn-east / beijing" />
                    </el-form-item>
                    <el-form-item label="消费方 DID">
                      <el-input v-model="policyForm.consumerDid" placeholder="did:tds:consumer-node" />
                    </el-form-item>
                    <el-form-item label="生效时间">
                      <el-input v-model="policyForm.validFrom" placeholder="2026-04-07T00:00:00Z" />
                    </el-form-item>
                    <el-form-item label="失效时间">
                      <el-input v-model="policyForm.validUntil" placeholder="2026-04-08T00:00:00Z" />
                    </el-form-item>
                  </el-form>
                  <div class="page-actions">
                    <el-button type="primary" @click="createPolicyDefinition">创建策略</el-button>
                    <el-button plain @click="loadTemplates">调用模板方法</el-button>
                  </div>
                </div>
              </article>

              <article class="panel-card" data-span="6">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">策略预览</h3>
                      <p class="panel-subtitle">左侧是前端本地组装，右侧是后端保留的模板接口 `/api/management/tds/templates/policy`。</p>
                    </div>
                  </div>
                  <el-tabs>
                    <el-tab-pane label="前端构造">
                      <pre class="data-pre">{{ JSON.stringify(policyPreview, null, 2) }}</pre>
                    </el-tab-pane>
                    <el-tab-pane label="后端模板">
                      <pre class="data-pre">{{ JSON.stringify(serverPolicyTemplate, null, 2) }}</pre>
                    </el-tab-pane>
                  </el-tabs>
                </div>
              </article>

              <article class="panel-card" data-span="12">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">现有策略</h3>
                      <p class="panel-subtitle">建议策略命名带上用途和边界，如 `policy-risk-cn-east-consumerA`。</p>
                    </div>
                  </div>
                  <el-table :data="policies" stripe>
                    <el-table-column prop="@id" label="策略 ID" min-width="220" show-overflow-tooltip />
                    <el-table-column label="权限数" width="110">
                      <template #default="{ row }">{{ policyPermissionCount(row) }}</template>
                    </el-table-column>
                    <el-table-column label="说明" min-width="260">
                      <template #default>
                        基础策略对象，供资产选择器和合同定义复用。
                      </template>
                    </el-table-column>
                  </el-table>
                  <el-empty v-if="!policies.length" description="暂无策略定义" />
                </div>
              </article>
            </div>
          </el-tab-pane>

          <el-tab-pane label="合同定义" name="contract">
            <div class="panel-grid">
              <article class="panel-card" data-span="6">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">创建 Contract Definition</h3>
                      <p class="panel-subtitle">合同定义把策略绑定到资产，让目录中真正出现可协商的 Offer。</p>
                    </div>
                  </div>
                  <el-form :model="contractForm" label-width="140px">
                    <el-form-item label="合同定义 ID">
                      <el-input v-model="contractForm.id" placeholder="contractdef-customer-risk" />
                    </el-form-item>
                    <el-form-item label="访问策略 ID">
                      <el-input v-model="contractForm.accessPolicyId" placeholder="policy-purpose-region" />
                    </el-form-item>
                    <el-form-item label="合同策略 ID">
                      <el-input v-model="contractForm.contractPolicyId" placeholder="policy-purpose-region" />
                    </el-form-item>
                    <el-form-item label="资产 ID">
                      <el-input v-model="contractForm.assetId" placeholder="asset-customer-risk-daily" />
                    </el-form-item>
                  </el-form>
                  <div class="page-actions">
                    <el-button type="primary" @click="createContractDefinition">创建合同定义</el-button>
                    <el-button plain @click="loadTemplates">刷新模板预览</el-button>
                  </div>
                </div>
              </article>

              <article class="panel-card" data-span="6">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">合同定义预览</h3>
                      <p class="panel-subtitle">后端预留的模板接口在这里直接可见，方便业务文档和脚本复用。</p>
                    </div>
                  </div>
                  <el-tabs>
                    <el-tab-pane label="前端构造">
                      <pre class="data-pre">{{ JSON.stringify(contractPreview, null, 2) }}</pre>
                    </el-tab-pane>
                    <el-tab-pane label="后端模板">
                      <pre class="data-pre">{{ JSON.stringify(serverContractTemplate, null, 2) }}</pre>
                    </el-tab-pane>
                  </el-tabs>
                </div>
              </article>

              <article class="panel-card" data-span="12">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">现有合同定义</h3>
                      <p class="panel-subtitle">如果业务方说“目录里看不到资产”，先检查这里是否已经把资产绑定到策略。</p>
                    </div>
                  </div>
                  <el-table :data="contractDefinitions" stripe>
                    <el-table-column prop="@id" label="合同定义 ID" min-width="220" show-overflow-tooltip />
                    <el-table-column prop="accessPolicyId" label="访问策略" min-width="180" show-overflow-tooltip />
                    <el-table-column prop="contractPolicyId" label="合同策略" min-width="180" show-overflow-tooltip />
                    <el-table-column label="资产选择器" min-width="220">
                      <template #default="{ row }">
                        {{ row.assetsSelector?.[0]?.operandRight || '-' }}
                      </template>
                    </el-table-column>
                  </el-table>
                  <el-empty v-if="!contractDefinitions.length" description="暂无合同定义" />
                </div>
              </article>
            </div>
          </el-tab-pane>

          <el-tab-pane label="谈判执行" name="negotiation">
            <div class="panel-grid">
              <article class="panel-card" data-span="5">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">拉取目录并发起谈判</h3>
                      <p class="panel-subtitle">先拉 Catalog，再选择资产的第一条 Offer Policy 发起 ContractRequest。</p>
                    </div>
                  </div>
                  <el-form :model="negotiationForm" label-width="130px">
                    <el-form-item label="Provider DSP">
                      <el-input v-model="negotiationForm.counterPartyAddress" placeholder="http://provider-host:8181/api/dsp" />
                    </el-form-item>
                  </el-form>
                  <div class="page-actions">
                    <el-button type="primary" :loading="catalogLoading" @click="loadCatalog">拉取目录</el-button>
                    <el-button plain :disabled="!selectedCatalogItem" @click="startNegotiation">发起谈判</el-button>
                  </div>
                  <div class="form-tip">当前已经修复了错误的请求体拼装问题，前端会把真实 `odrl:permission` 数组传给后端，而不是误把资产 ID 当成权限。</div>
                </div>
              </article>

              <article class="panel-card" data-span="7">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">对端目录</h3>
                      <p class="panel-subtitle">选择的资产会显示 Offer Policy 数量和资产名称。</p>
                    </div>
                  </div>
                  <el-table :data="catalogItems" stripe>
                    <el-table-column label="选择" width="80">
                      <template #default="{ row }">
                        <el-radio :model-value="selectedCatalogId" :label="row['@id']" @change="selectedCatalogId = row['@id']">
                          &nbsp;
                        </el-radio>
                      </template>
                    </el-table-column>
                    <el-table-column label="资产名称" min-width="220" show-overflow-tooltip>
                      <template #default="{ row }">{{ offerName(row) }}</template>
                    </el-table-column>
                    <el-table-column prop="@id" label="资产 ID" min-width="220" show-overflow-tooltip />
                    <el-table-column label="Offer 数" width="100">
                      <template #default="{ row }">{{ offerPolicies(row).length }}</template>
                    </el-table-column>
                  </el-table>
                  <el-empty v-if="!catalogLoading && !catalogItems.length" description="请先拉取对端目录" />
                </div>
              </article>

              <article class="panel-card" data-span="12">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">谈判记录</h3>
                      <p class="panel-subtitle">看 `state` 是否进入 `FINALIZED`，并提取 `contractAgreementId` 给传输页使用。</p>
                    </div>
                  </div>
                  <el-table :data="negotiations" stripe>
                    <el-table-column prop="@id" label="谈判 ID" min-width="220" show-overflow-tooltip />
                    <el-table-column prop="counterPartyAddress" label="对端地址" min-width="220" show-overflow-tooltip />
                    <el-table-column prop="state" label="状态" width="120">
                      <template #default="{ row }">
                        <el-tag :type="negotiationStateType(row.state)">{{ row.state || '-' }}</el-tag>
                      </template>
                    </el-table-column>
                    <el-table-column prop="contractAgreementId" label="协议 ID" min-width="220" show-overflow-tooltip />
                    <el-table-column label="操作" width="90" fixed="right">
                      <template #default="{ row }">
                        <el-button type="primary" link @click="showNegotiationDetail(row['@id'])">详情</el-button>
                      </template>
                    </el-table-column>
                  </el-table>
                </div>
              </article>
            </div>
          </el-tab-pane>
        </el-tabs>
      </div>
    </section>

    <el-drawer v-model="detailVisible" title="谈判详情" size="520px">
      <pre class="data-pre">{{ JSON.stringify(detailData, null, 2) }}</pre>
    </el-drawer>
  </div>
</template>
