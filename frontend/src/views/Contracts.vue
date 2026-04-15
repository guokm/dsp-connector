<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  DEFAULT_PROVIDER_DSP_ADDRESS,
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
  listContractDefsPage,
  listNegotiationsPage,
  listPoliciesPage,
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
const pageSize = 10
const policyPage = ref(1)
const policyHasNext = ref(false)
const contractPage = ref(1)
const contractHasNext = ref(false)
const negotiationPage = ref(1)
const negotiationHasNext = ref(false)
const catalogPage = ref(1)

const policyForm = ref({
  id: 'policy-purpose-region',
  purpose: '',
  region: '',
  consumerDid: '',
  identityFieldName: 'industry',
  identityFieldValue: '',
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
  counterPartyAddress: DEFAULT_PROVIDER_DSP_ADDRESS,
})

const serverPolicyTemplate = ref(null)
const serverContractTemplate = ref(null)

const policyPreview = computed(() => buildPolicyDefinitionPayload(policyForm.value))
const contractPreview = computed(() => buildContractDefinitionPayload(contractForm.value))
const selectedCatalogItem = computed(() => catalogItems.value.find((item) => item['@id'] === selectedCatalogId.value) || null)
const contractAssetIds = computed(() => parseDelimitedValues(contractForm.value.assetId))
const policyPageCount = computed(() => (policyHasNext.value ? policyPage.value + 1 : Math.max(1, policyPage.value)))
const contractPageCount = computed(() => (contractHasNext.value ? contractPage.value + 1 : Math.max(1, contractPage.value)))
const negotiationPageCount = computed(() => (negotiationHasNext.value ? negotiationPage.value + 1 : Math.max(1, negotiationPage.value)))
const pagedCatalogItems = computed(() => {
  const start = (catalogPage.value - 1) * pageSize
  return catalogItems.value.slice(start, start + pageSize)
})
const catalogPageCount = computed(() => Math.max(1, Math.ceil(catalogItems.value.length / pageSize) || 1))

function parseDelimitedValues(value) {
  if (!value) return []
  return `${value}`
    .split(/[\n,]+/g)
    .map((item) => item.trim())
    .filter(Boolean)
}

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
    listPoliciesPage((policyPage.value - 1) * pageSize, pageSize),
    listContractDefsPage((contractPage.value - 1) * pageSize, pageSize),
    listNegotiationsPage((negotiationPage.value - 1) * pageSize, pageSize),
  ])

  policies.value = policyResult.status === 'fulfilled' ? policyResult.value.items || [] : []
  contractDefinitions.value = contractResult.status === 'fulfilled' ? contractResult.value.items || [] : []
  negotiations.value = negotiationResult.status === 'fulfilled' ? negotiationResult.value.items || [] : []
  policyHasNext.value = policyResult.status === 'fulfilled' ? !!policyResult.value.hasNext : false
  contractHasNext.value = contractResult.status === 'fulfilled' ? !!contractResult.value.hasNext : false
  negotiationHasNext.value = negotiationResult.status === 'fulfilled' ? !!negotiationResult.value.hasNext : false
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
  if (!contractForm.value.id || !contractAssetIds.value.length) {
    ElMessage.warning('合同定义 ID 和资产 ID 必填。')
    return
  }

  const definitions = Array.isArray(contractPreview.value) ? contractPreview.value : [contractPreview.value]

  try {
    for (const definition of definitions) {
      await createContractDef(definition)
    }

    ElMessage.success(
      definitions.length > 1
        ? `已批量创建 ${definitions.length} 个 Contract Definition。`
        : 'Contract Definition 已创建。',
    )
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
    catalogPage.value = 1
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
    await initiateNegotiation(negotiationForm.value.counterPartyAddress, policyId, normalizedPermissions, {
      assetId: offer['@id'],
    })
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

async function changePolicyPage(page) {
  policyPage.value = page
  await load()
}

async function changeContractPage(page) {
  contractPage.value = page
  await load()
}

async function changeNegotiationPage(page) {
  negotiationPage.value = page
  await load()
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
                    <el-form-item label="身份字段">
                      <div class="inline-field-group">
                        <el-input v-model="policyForm.identityFieldName" placeholder="industry / memberLevel / organizationId" />
                        <el-input v-model="policyForm.identityFieldValue" placeholder="finance / gold / org-bank-a" />
                      </div>
                      <div class="form-tip">策略不再把行业写死在 DID 里。这里填的是由身份颁发模块签发的身份字段，例如 `industry=finance`、`memberLevel=gold`。</div>
                    </el-form-item>
                    <el-form-item>
                      <template #label>
                        <span class="field-label">
                          消费方 DID
                          <el-tooltip content="支持多个消费方 DID，使用换行或逗号分隔。系统会为每个 DID 生成一条独立 permission。" placement="top">
                            <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                          </el-tooltip>
                        </span>
                      </template>
                      <el-input
                        v-model="policyForm.consumerDid"
                        type="textarea"
                        :rows="3"
                        placeholder="did:tds:consumer-node-a&#10;did:tds:consumer-node-b"
                      />
                      <div class="form-tip">支持多个消费方 DID，使用换行或逗号分隔。系统会为每个消费方生成一条独立 permission。</div>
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
                      <p class="panel-subtitle">左侧是前端本地组装，右侧是后端保留的模板接口 `/api/management/tds/templates/policy`。如果填了多个消费方 DID，会看到多条 permission。</p>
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
                      <p class="panel-subtitle">建议策略命名带上用途和边界，如 `policy-risk-cn-east-consumerA`。如果一个策略允许多个消费方，权限数会大于 1。</p>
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
                  <div style="display:flex; justify-content:flex-end; margin-top:16px;">
                    <el-pagination
                      :current-page="policyPage"
                      :page-size="pageSize"
                      layout="prev, pager, next"
                      :page-count="policyPageCount"
                      @current-change="changePolicyPage"
                    />
                  </div>
                  <div class="table-note">当前表单会把多个 `consumerDid` 拆成多条 `odrl:permission`，适合“一个策略覆盖多个指定消费方”的场景。</div>
                </div>
              </article>

              <article class="panel-card" data-span="12">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">策略填写说明</h3>
                      <p class="panel-subtitle">这几条是运营最容易问到的口径，直接按这里理解即可。</p>
                    </div>
                  </div>
                  <div class="help-list">
                    <div class="help-item">
                      <div class="help-title">多个消费方怎么填</div>
                      <div class="help-text">在 `消费方 DID` 输入框中用换行或逗号分隔多个 DID。</div>
                      <div class="form-tip">系统会为每个 DID 生成一条独立 permission，例如一个策略同时允许 `did:tds:consumer-a` 和 `did:tds:consumer-b`。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">一个策略为什么会有多条 permission</div>
                      <div class="help-text">因为每条 permission 都承载一套可执行约束。</div>
                      <div class="form-tip">当多个消费方共用同一套用途、区域、时间窗口时，拆成多条 permission 最清晰，也最符合当前治理场景。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">什么时候不用填 consumerDid</div>
                      <div class="help-text">当这份数据不是只给特定消费方，而是按用途、区域和时效统一控制时，可以不填。</div>
                      <div class="form-tip">这类策略会更宽松，适合统一对外开放目录但仍保留其他治理边界的场景。</div>
                    </div>
                  </div>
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
                      <p class="panel-subtitle">合同定义把策略绑定到资产，让目录中真正出现可协商的 Offer。当前页面支持多个资产 ID，但会按资产逐个创建多个合同定义。</p>
                    </div>
                  </div>
                  <el-form :model="contractForm" label-width="140px">
                    <el-form-item label="合同定义 ID">
                      <el-input v-model="contractForm.id" placeholder="contractdef-customer-risk" />
                    </el-form-item>
                    <el-form-item>
                      <template #label>
                        <span class="field-label">
                          访问策略 ID
                          <el-tooltip content="决定谁能看到或访问这个资产。简单场景下可与合同策略使用同一个策略 ID。" placement="top">
                            <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                          </el-tooltip>
                        </span>
                      </template>
                      <el-input v-model="contractForm.accessPolicyId" placeholder="policy-purpose-region" />
                    </el-form-item>
                    <el-form-item>
                      <template #label>
                        <span class="field-label">
                          合同策略 ID
                          <el-tooltip content="决定正式签约后的合同约束。当前多数场景会与访问策略相同，但语义上可以单独配置。" placement="top">
                            <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                          </el-tooltip>
                        </span>
                      </template>
                      <el-input v-model="contractForm.contractPolicyId" placeholder="policy-purpose-region" />
                    </el-form-item>
                    <el-form-item>
                      <template #label>
                        <span class="field-label">
                          资产 ID
                          <el-tooltip content="支持多个资产 ID，使用换行或逗号分隔。系统会按资产逐个创建多条合同定义，而不是塞进同一条选择器。" placement="top">
                            <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                          </el-tooltip>
                        </span>
                      </template>
                      <el-input
                        v-model="contractForm.assetId"
                        type="textarea"
                        :rows="4"
                        placeholder="asset-customer-risk-daily&#10;asset-inventory-snapshot"
                      />
                      <div class="form-tip">支持多个资产 ID，使用换行或逗号分隔。系统会为每个资产生成一个单独的 Contract Definition，ID 会自动追加资产后缀。</div>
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
                      <p class="panel-subtitle">后端预留的模板接口在这里直接可见，方便业务文档和脚本复用。多资产时会返回一个定义数组，而不是把多个资产硬塞进同一个选择器。</p>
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
                      <p class="panel-subtitle">如果业务方说“目录里看不到资产”，先检查这里是否已经把资产绑定到策略。多资产场景下，你应该看到多条合同定义，而不是一条里塞多个资产 ID。</p>
                    </div>
                  </div>
                  <el-table :data="contractDefinitions" stripe>
                    <el-table-column prop="@id" label="合同定义 ID" min-width="220" show-overflow-tooltip />
                    <el-table-column prop="accessPolicyId" label="访问策略" min-width="180" show-overflow-tooltip />
                    <el-table-column prop="contractPolicyId" label="合同策略" min-width="180" show-overflow-tooltip />
                    <el-table-column label="资产选择器" min-width="220">
                      <template #default="{ row }">
                        {{ row.assetsSelector?.map((item) => item.operandRight).filter(Boolean).join(', ') || '-' }}
                      </template>
                    </el-table-column>
                  </el-table>
                  <el-empty v-if="!contractDefinitions.length" description="暂无合同定义" />
                  <div style="display:flex; justify-content:flex-end; margin-top:16px;">
                    <el-pagination
                      :current-page="contractPage"
                      :page-size="pageSize"
                      layout="prev, pager, next"
                      :page-count="contractPageCount"
                      @current-change="changeContractPage"
                    />
                  </div>
                  <div class="table-note">EDC 的 `assetsSelector` 是筛选条件列表，不适合直接把多个不同资产 ID 塞进同一条规则。当前页面采用“批量创建多个合同定义”的方式，语义更稳。</div>
                </div>
              </article>

              <article class="panel-card" data-span="12">
                <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">多资产合同说明</h3>
                      <p class="panel-subtitle">页面支持多资产输入，但落地方式不是一个合同定义绑定多个资产，而是批量创建。</p>
                    </div>
                  </div>
                  <div class="help-list">
                    <div class="help-item">
                      <div class="help-title">为什么不直接塞多个资产 ID</div>
                      <div class="help-text">因为 `assetsSelector` 本质上是筛选条件列表，不是“资产 ID 数组”字段。</div>
                      <div class="form-tip">如果把多个不同资产 ID 直接塞进一条合同定义，语义并不稳，后续目录、审计和排障都会更难看懂。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">现在实际会发生什么</div>
                      <div class="help-text">如果你输入 3 个资产 ID，系统会自动创建 3 条合同定义。</div>
                      <div class="form-tip">每条合同定义仍然只绑定一个资产，ID 会自动附加资产后缀，方便区分和核账。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">什么时候要做真正的“多资产一合同”</div>
                      <div class="help-text">当业务要求按数据组、主题或标签统一开放时。</div>
                      <div class="form-tip">这种场景更适合按资产元数据分组筛选，需要研发扩展更通用的选择器，而不是在页面里简单堆多个资产 ID。</div>
                    </div>
                  </div>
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
                      <el-input v-model="negotiationForm.counterPartyAddress" placeholder="https://provider.example.com/api/protocol/2025-1" />
                      <div class="form-tip">这里填的是 Consumer Connector 服务端真正去访问的 Provider 协议地址。Docker 双节点演示默认使用 `http://tds-edc-connector:8183/api/protocol/2025-1`；生产环境建议替换成经 APISIX 暴露出来的 Provider 域名，不要再填旧的 `/api/dsp`。</div>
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
                  <el-table :data="pagedCatalogItems" stripe>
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
                  <div v-if="catalogItems.length" style="display:flex; justify-content:flex-end; margin-top:16px;">
                    <el-pagination
                      v-model:current-page="catalogPage"
                      :page-size="pageSize"
                      layout="prev, pager, next"
                      :page-count="catalogPageCount"
                    />
                  </div>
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
                  <div style="display:flex; justify-content:flex-end; margin-top:16px;">
                    <el-pagination
                      :current-page="negotiationPage"
                      :page-size="pageSize"
                      layout="prev, pager, next"
                      :page-count="negotiationPageCount"
                      @current-change="changeNegotiationPage"
                    />
                  </div>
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
