<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { extractError, getTdsPersistence, getTdsStatus } from '../api/edc'

const loading = ref(false)
const status = ref(null)
const persistence = ref(null)
const currentOrigin = typeof window !== 'undefined' ? window.location.origin : 'https://provider.example.com'

const runtimeEndpoints = computed(() => [
  {
    name: 'Provider Management API',
    baseUrl: `${currentOrigin}/api/provider/management`,
    purpose: '资产、策略、合同定义、模板、钱包与 `/tds/*` 治理查询默认走这里。',
  },
  {
    name: 'Consumer Management API',
    baseUrl: `${currentOrigin}/api/consumer/management`,
    purpose: '目录、谈判、传输这些跨 Connector 交换动作默认走这里。',
  },
  {
    name: 'EDC DSP 2025 API',
    baseUrl: 'https://provider.example.com/api/protocol/2025-1',
    purpose: '通过 APISIX 或其他网关公开给对端 Connector 的 Provider 协议地址，Catalog、Negotiation、Transfer 都走这里。',
  },
  {
    name: 'Frontend Console',
    baseUrl: currentOrigin,
    purpose: '业务、运维、数仓团队统一操作与查看界面；生产建议由 APISIX 统一承载。',
  },
  {
    name: 'Identity Issuer Service',
    baseUrl: 'http://127.0.0.1:8092/api/identity',
    purpose: '独立身份颁发服务，负责身份主档、VC 签发、撤销和 DCP/VC 可信身份底账。',
  },
  {
    name: 'Mock Warehouse',
    baseUrl: 'http://127.0.0.1:8090',
    purpose: '本地联调的样例数仓接口，帮助先打通查询模板与数据流。',
  },
])

const managementApis = [
  { method: 'POST', path: '/v3/assets', purpose: '创建资产', storage: 'Postgres.public.edc_asset' },
  { method: 'POST', path: '/v3/assets/request', purpose: '分页查询资产', storage: 'Postgres.public.edc_asset' },
  { method: 'DELETE', path: '/v3/assets/{assetId}', purpose: '删除资产', storage: 'Postgres.public.edc_asset' },
  { method: 'POST', path: '/v3/policydefinitions', purpose: '创建策略定义', storage: 'Postgres.public.edc_policydefinitions' },
  { method: 'POST', path: '/v3/policydefinitions/request', purpose: '查询策略定义', storage: 'Postgres.public.edc_policydefinitions' },
  { method: 'POST', path: '/v3/contractdefinitions', purpose: '创建合同定义', storage: 'Postgres.public.edc_contract_definitions' },
  { method: 'POST', path: '/v3/contractdefinitions/request', purpose: '查询合同定义', storage: 'Postgres.public.edc_contract_definitions' },
  { method: 'POST', path: '/v3/catalog/request', purpose: '拉取目录', storage: '运行时查询，不直接落库' },
  { method: 'POST', path: '/v3/contractnegotiations', purpose: '发起谈判', storage: 'Postgres.public.edc_contract_negotiation / edc_contract_agreement' },
  { method: 'POST', path: '/v3/contractnegotiations/request', purpose: '查询谈判', storage: 'Postgres.public.edc_contract_negotiation' },
  { method: 'GET', path: '/v3/contractnegotiations/{id}', purpose: '读取谈判详情', storage: 'Postgres.public.edc_contract_negotiation' },
  { method: 'POST', path: '/v3/transferprocesses', purpose: '发起传输', storage: 'Postgres.public.edc_transfer_process / edc_edr_entry / edc_accesstokendata' },
  { method: 'POST', path: '/v3/transferprocesses/request', purpose: '查询传输', storage: 'Postgres.public.edc_transfer_process' },
  { method: 'GET', path: '/v3/transferprocesses/{id}', purpose: '读取传输详情', storage: 'Postgres.public.edc_transfer_process' },
]

const governanceApis = [
  { method: 'GET', path: '/tds/status', purpose: '查看区块链、DID、合同存证、审计和 Token 模块状态' },
  { method: 'GET', path: '/tds/persistence', purpose: '查看策略、合同、传输、审计、链上数据分别存到哪里' },
  { method: 'GET', path: '/tds/dids/{did}', purpose: '查询 DID 文档和激活状态' },
  { method: 'GET', path: '/tds/identity/status', purpose: '查询身份颁发服务状态，并确认当前是走 identity-service 还是走链上 DID 文档校验' },
  { method: 'POST', path: '/tds/identity/profiles', purpose: '创建或更新身份主档，统一维护 participantId、DID 和 identityFields' },
  { method: 'GET', path: '/tds/identity/profiles', purpose: '分页查询身份主档' },
  { method: 'POST', path: '/tds/identity/credentials/issue', purpose: '签发身份凭证，生成可撤销 VC 载荷快照' },
  { method: 'GET', path: '/tds/identity/credentials', purpose: '分页查询身份凭证' },
  { method: 'POST', path: '/tds/identity/credentials/{credentialId}/revoke', purpose: '撤销一张身份凭证' },
  { method: 'GET', path: '/tds/nodes', purpose: '查看本地节点目录缓存，并可附带当前节点信息' },
  { method: 'POST', path: '/tds/nodes/discover', purpose: '按 DID 主动发现其他 Connector 节点，并写入本地目录缓存' },
  { method: 'POST', path: '/tds/nodes/sync', purpose: '从链上分页同步已注册节点到本地目录缓存' },
  { method: 'GET', path: '/tds/contracts/{contractId}', purpose: '查询合同链上状态和本地审计关联' },
  { method: 'GET', path: '/tds/transfers/{transferId}', purpose: '查询传输审计、哈希、字节数和奖励节点' },
  { method: 'POST', path: '/tds/business/transfers', purpose: '补录一次传输对应的平台申请人、机构、审批单和用途' },
  { method: 'GET', path: '/tds/business/transfers/{transferId}', purpose: '查询一次传输对应的业务发布、申请和分账台账' },
  { method: 'GET', path: '/tds/business/settlements', purpose: '按发布账号或申请账号查询近期业务分账台账' },
  { method: 'GET', path: '/tds/tokens', purpose: '查询最近 Token 奖励列表，可按节点过滤' },
  { method: 'GET', path: '/tds/tokens/{nodeAddress}', purpose: '查询节点余额和最近奖励' },
  { method: 'GET', path: '/tds/warehouse-templates', purpose: '分页查询数仓查询模板，数据库优先、文件兜底' },
  { method: 'GET', path: '/tds/warehouse-templates/{templateId}', purpose: '读取单个查询模板详情' },
  { method: 'POST', path: '/tds/warehouse-templates', purpose: '创建或更新查询模板映射' },
  { method: 'POST', path: '/tds/warehouse-templates/bootstrap', purpose: '把 properties 默认模板导入 MySQL 维护表' },
  { method: 'DELETE', path: '/tds/warehouse-templates/{templateId}', purpose: '删除一个数据库维护的查询模板' },
  { method: 'POST', path: '/tds/wallets', purpose: '创建或更新用户数字钱包账户' },
  { method: 'GET', path: '/tds/wallets', purpose: '按钱包账号或 Connector 查询钱包账户' },
  { method: 'GET', path: '/tds/wallets/{walletUserId}', purpose: '读取某个钱包账号在指定 Connector 下的钱包信息' },
  { method: 'POST', path: '/tds/wallet-recharges', purpose: '按钱包账号 / 钱包 DID 发起链上手工充值' },
  { method: 'GET', path: '/tds/wallet-recharges', purpose: '按钱包账号、钱包 DID、Connector 或状态查询充值流水' },
  { method: 'GET', path: '/tds/wallet-recharges/{rechargeId}', purpose: '读取单条钱包充值流水' },
  { method: 'GET', path: '/tds/wallet-settlements', purpose: '按钱包账号或 Connector 查询用户分账流水' },
  { method: 'GET', path: '/tds/wallet-settlements/{settlementId}', purpose: '读取单条用户分账流水' },
  { method: 'GET', path: '/tds/templates/policy', purpose: '生成策略定义模板，支持多个 consumerDid 并生成多条 permission' },
  { method: 'GET', path: '/tds/templates/contract-definition', purpose: '生成合同定义模板，多个 assetId 会展开成多条合同定义' },
]

const fieldGuides = [
  {
    title: 'queryTemplateId',
    summary: '数仓查询模板编号，不是 SQL 本身。',
    detail: '例如 `mockCustomerRisk` 会在模板维护表里映射到 `/query/customer_risk?bizDate=${0}&region=${1}`。运营只填模板编号和参数，真正的查询入口、SQL 或 HTTP 细节由模板维护。',
  },
  {
    title: 'type=GroupWarehouse',
    summary: '数仓查询型资产类型。',
    detail: 'EDC 看到这个类型后，不会直接读文件，而是交给自定义数据源工厂解析模板，选择 JDBC/HTTP 执行器，把查询结果转成数据流后再传输出去。',
  },
  {
    title: 'identityField',
    summary: '身份字段约束，不再把准入属性写死在 DID 里。',
    detail: '像 `industry`、`memberLevel`、`organizationId` 这类条件，应由身份颁发模块签入 `identityFields/credentialSubject`，策略模板使用 `identityField=field=value` 做约束，谈判和目录评估时再去校验。',
  },
  {
    title: 'anchorOnChain / chainSourceMode',
    summary: '身份校验来源开关。',
    detail: '`anchorOnChain=false` 表示 Connector 从 identity-service 读取身份主档和凭证；`anchorOnChain=true` 表示 Connector 优先从链上 DID 文档读取身份字段与凭证快照。',
  },
  {
    title: '多个 Asset ID',
    summary: '页面支持一次填多个资产。',
    detail: '系统不会把多个不同资产 ID 硬塞进同一个 `assetsSelector`，而是自动批量创建多条合同定义，每个资产对应一条，便于运营核账与排障。',
  },
  {
    title: 'publisherUserId / requesterUserId',
    summary: '平台账号层责任归属字段。',
    detail: '链上 DID 仍然代表连接器节点或机构节点；发布账号和申请账号保留在 MySQL 本地业务台账中，用于审批追溯、运营核账和二次分账。',
  },
  {
    title: 'connectorId',
    summary: '业务可识别的发布 Connector 标识。',
    detail: '`nodeDid` 解决的是可信身份，`connectorId` 解决的是平台路由和核账口径。数字钱包现在拆成“钱包主档 + Connector 绑定关系”，分账时优先按 `publisherUserId + connectorDid` 命中，并兼容 `connectorId` 做路由和核账。',
  },
  {
    title: 'counterPartyDid / providerDid / connectorDid',
    summary: '面向节点发现的 DID 入参。',
    detail: '当业务侧只知道对端 DID，不想维护 DSP 地址时，可以先调用 `/tds/nodes/discover` 做单点发现，或者调用 `/tds/nodes/sync` 从链上批量同步节点目录；SDK 也支持在目录、谈判、传输请求里直接传这些 DID 字段，让它自动解析 `serviceEndpoint` 并补成真实协议地址。',
  },
]

const storageHighlights = computed(() => {
  if (!persistence.value) return []

  return [
    {
      title: '控制面状态',
      description: '资产、策略、合同定义、谈判、传输、EDR 与访问令牌统一持久化到 Postgres。',
      payload: persistence.value.controlPlane,
    },
    {
      title: '审计与奖励台账',
      description: '本地审计、奖励结算、数字钱包和用户分账流水保留在 MySQL，方便联调、补偿和运营核账。',
      payload: persistence.value.auditAndRewards,
    },
    {
      title: '身份颁发服务',
      description: '身份主档和 VC 凭证单独落在 identity-service，给策略评估、谈判强校验和后续 DCP 切换提供底账。',
      payload: persistence.value.identityService,
    },
    {
      title: '链上事实',
      description: '身份、合同存证、Token 奖励和用户分账存证最终以 FISCO BCOS 合约状态为准。',
      payload: persistence.value.blockchain,
    },
  ]
})

async function load() {
  loading.value = true
  try {
    const [statusResult, persistenceResult] = await Promise.all([
      getTdsStatus(),
      getTdsPersistence(),
    ])
    status.value = statusResult
    persistence.value = persistenceResult
  } catch (error) {
    ElMessage.error(`读取接口中心数据失败: ${extractError(error)}`)
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="view-shell" v-loading="loading">
    <section class="page-banner">
      <span class="page-kicker">API Center</span>
      <h2 class="page-title">把接口、存储和治理边界收口到一个可操作的入口</h2>
      <p class="page-description">
        业务、运维和数仓团队不需要分别翻代码、翻文档、猜数据库。这里把可调用接口、状态判断方法和数据落点集中展示，作为统一口径。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="load">刷新接口状态</el-button>
      </div>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">运行入口</h3>
              <p class="panel-subtitle">先认清入口，再谈调用。控制面、DSP、治理查询和数仓联调不是同一个端口。</p>
            </div>
          </div>
          <div class="help-list">
            <div v-for="item in runtimeEndpoints" :key="item.name" class="help-item">
              <div class="help-title">{{ item.name }}</div>
              <div class="help-text">{{ item.baseUrl }}</div>
              <div class="form-tip">{{ item.purpose }}</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">关键字段释义</h3>
              <p class="panel-subtitle">这里收口最容易被问混的几个字段，避免运营、业务和数仓团队各自按自己的理解沟通。</p>
            </div>
          </div>
          <div class="help-list">
            <div v-for="item in fieldGuides" :key="item.title" class="help-item">
              <div class="help-title">{{ item.title }}</div>
              <div class="help-text">{{ item.summary }}</div>
              <div class="form-tip">{{ item.detail }}</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="7">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">控制面 API</h3>
              <p class="panel-subtitle">双 Connector 模式下，Provider 管理接口和 Consumer 管理接口不要再混成一个 base URL；前者负责发布与治理，后者负责交换执行。</p>
            </div>
          </div>
          <el-table :data="managementApis" stripe>
            <el-table-column prop="method" label="方法" width="90" />
            <el-table-column prop="path" label="路径" min-width="220" show-overflow-tooltip />
            <el-table-column prop="purpose" label="用途" min-width="220" show-overflow-tooltip />
            <el-table-column prop="storage" label="主要落点" min-width="260" show-overflow-tooltip />
          </el-table>
        </div>
      </article>

      <article class="panel-card" data-span="5">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">治理查询 API</h3>
              <p class="panel-subtitle">这些接口同样走 management 端口，但关注的是可信事实、审计和模板生成。</p>
            </div>
          </div>
          <div class="help-list">
            <div v-for="item in governanceApis" :key="item.path" class="help-item">
              <div class="toolbar">
                <div class="help-title">{{ item.path }}</div>
                <span class="chip">{{ item.method }}</span>
              </div>
              <div class="help-text">{{ item.purpose }}</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">存储落点</h3>
              <p class="panel-subtitle">这部分直接来自 `/api/management/tds/persistence`，前后端和文档都以它为准。</p>
            </div>
          </div>
          <div class="panel-grid">
            <article v-for="item in storageHighlights" :key="item.title" class="panel-card" data-span="4">
              <div class="panel-inner compact-panel">
                <h4 class="panel-title">{{ item.title }}</h4>
                <p class="panel-subtitle">{{ item.description }}</p>
                <pre class="data-pre">{{ JSON.stringify(item.payload, null, 2) }}</pre>
              </div>
            </article>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">治理状态快照</h3>
              <p class="panel-subtitle">启动验证时，优先看这段 JSON；它已经覆盖链、身份、合同、审计、Token 和数字钱包六条链路。</p>
            </div>
          </div>
          <pre class="data-pre">{{ JSON.stringify(status, null, 2) }}</pre>
        </div>
      </article>
    </section>
  </div>
</template>

<style scoped>
.compact-panel {
  min-height: 100%;
}
</style>
