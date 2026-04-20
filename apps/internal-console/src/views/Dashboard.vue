<script setup>
import { computed, onMounted, ref } from 'vue'
import { getTdsStatus, listAssets, listNegotiations, listTransfers } from '../api/edc'

const loading = ref(true)
const status = ref(null)
const assets = ref([])
const negotiations = ref([])
const transfers = ref([])

const metrics = computed(() => {
  const transferList = transfers.value
  const finalized = negotiations.value.filter((item) => ['FINALIZED', 'AGREED'].includes(item.state)).length
  const completed = transferList.filter((item) => item.state === 'COMPLETED').length

  return [
    { label: '已注册资产', value: assets.value.length, caption: 'GroupWarehouse 与其他资产统一纳管' },
    { label: '可执行协议', value: finalized, caption: '已完成谈判，可直接触发传输' },
    { label: '传输任务', value: transferList.length, caption: '包含进行中、成功和失败任务' },
    { label: '完成率', value: `${transferList.length ? Math.round((completed / transferList.length) * 100) : 0}%`, caption: `${completed} / ${transferList.length || 0} 已完成` },
  ]
})

const moduleCards = computed(() => {
  if (!status.value) return []

  return [
    {
      title: '区块链底座',
      ready: Boolean(status.value.blockchain?.ready),
      description: status.value.blockchain?.enabled
        ? `RPC: ${status.value.blockchain?.peer || '未配置'}`
        : '当前未开启链连接，适合本地无链联调。',
      footnote: status.value.blockchain?.lastError || `群组: ${status.value.blockchain?.group || 'group0'}`,
    },
    {
      title: 'DID 身份',
      ready: Boolean(status.value.did?.ready),
      description: status.value.did?.localDid || '本地节点 DID 尚未注册。',
      footnote: status.value.did?.ready ? '可进行身份解析与链上校验。' : '需要部署 DIDRegistry 并授予 registrar。',
    },
    {
      title: '身份颁发',
      ready: Boolean(status.value.identityIssuer?.ready),
      description: status.value.identityIssuer?.issuerDid || '身份颁发服务尚未对接。',
      footnote: status.value.identityIssuer?.ready
        ? `支持: ${(status.value.identityIssuer?.supportedCredentialTypes || []).join(', ') || '身份凭证'}`
        : '需要 identity-service 提供主档、签发和撤销能力。',
    },
    {
      title: '合同存证',
      ready: Boolean(status.value.contractAnchoring?.ready),
      description: '传输完成后落 MySQL，并按 contractId 上链封存。',
      footnote: status.value.contractAnchoring?.ready ? 'DataContractNotary 已就绪。' : '当前仅保留接口与本地审计闭环。',
    },
    {
      title: 'Token 激励',
      ready: Boolean(status.value.token?.ready),
      description: '按照 rewardId=contractId:nodeAddress 幂等结算。',
      footnote: status.value.token?.ready ? 'IncentiveToken 已可查余额与台账。' : '链上 mint 与 minter 授权尚未启用。',
    },
  ]
})

const quickGuides = [
  {
    title: 'queryTemplateId',
    text: '它是数仓查询模板编号，不是 SQL 本身。运营填的是模板名和参数，真正的 JDBC / HTTP 查询细节在白名单模板里维护。',
  },
  {
    title: 'type=GroupWarehouse',
    text: '它表示“数仓查询型资产”。传输时不会直接读文件，而是先按模板执行查询，再把结果流式传给消费方。',
  },
  {
    title: 'identityField',
    text: '像 industry、memberLevel、organizationId 这类准入条件，不要再写进 DID 字符串。它们应该由身份颁发模块签发，再通过策略里的 identityField 约束校验。',
  },
  {
    title: '多个 Asset ID',
    text: '合同页支持一次填多个资产，但系统会按资产批量创建多条合同定义，而不是把多个资产硬塞进同一条选择器。',
  },
]

const recentTransfers = computed(() => transfers.value.slice(0, 6))

async function load() {
  loading.value = true
  const [statusResult, assetsResult, negotiationsResult, transfersResult] = await Promise.allSettled([
    getTdsStatus(),
    listAssets(0, 100),
    listNegotiations(0, 100),
    listTransfers(0, 100),
  ])

  status.value = statusResult.status === 'fulfilled' ? statusResult.value : null
  assets.value = assetsResult.status === 'fulfilled' ? assetsResult.value : []
  negotiations.value = negotiationsResult.status === 'fulfilled' ? negotiationsResult.value : []
  transfers.value = transfersResult.status === 'fulfilled' ? transfersResult.value : []
  loading.value = false
}

function transferStateType(state) {
  const mapping = {
    COMPLETED: 'success',
    STARTED: 'primary',
    PROVISIONED: 'primary',
    PROVISIONING: 'warning',
    REQUESTED: 'info',
    TERMINATED: 'danger',
    ERROR: 'danger',
  }
  return mapping[state] || 'info'
}

onMounted(load)
</script>

<template>
  <div class="view-shell" v-loading="loading">
    <section class="page-banner">
      <span class="page-kicker">Operations Center</span>
      <h2 class="page-title">把可信数据交换拆成可运营、可追责、可复盘的流水线</h2>
      <p class="page-description">
        这不是演示页。这里把资产、策略、合同、数据传输、链上存证和 Token 台账放进同一张作战面板，方便业务、运维和数仓团队在一处完成联调和核账。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="$router.push('/assets')">
          去注册资产
        </el-button>
        <el-button plain @click="$router.push('/contracts')">
          配置策略与合同
        </el-button>
        <el-button plain @click="$router.push('/api-center')">
          查看字段释义
        </el-button>
        <el-button plain @click="$router.push('/trust')">
          查看链上治理
        </el-button>
        <el-button plain @click="$router.push('/identities')">
          进入身份颁发
        </el-button>
      </div>
    </section>

    <section class="metric-grid">
      <article v-for="metric in metrics" :key="metric.label" class="metric-card">
        <div class="metric-label">{{ metric.label }}</div>
        <div class="metric-value">{{ metric.value }}</div>
        <div class="metric-caption">{{ metric.caption }}</div>
      </article>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="7">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">治理模块状态</h3>
              <p class="panel-subtitle">先确认底座，再让业务方上手。这里直接显示链、身份、合同存证和 Token 的可用性。</p>
            </div>
            <el-button plain @click="load">刷新</el-button>
          </div>

          <div class="help-list">
            <div v-for="item in moduleCards" :key="item.title" class="help-item">
              <div class="toolbar">
                <div class="help-title">{{ item.title }}</div>
                <span class="status-pill" :class="item.ready ? 'online' : 'pending'">
                  {{ item.ready ? '已就绪' : '待补齐' }}
                </span>
              </div>
              <div class="help-text">{{ item.description }}</div>
              <div class="form-tip">{{ item.footnote }}</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="5">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">业务落地顺序</h3>
              <p class="panel-subtitle">业务团队按这个顺序走，联调阻力最小。</p>
            </div>
          </div>
          <div class="help-list">
            <div class="help-item">
              <div class="help-title">1. 发布资产</div>
              <div class="help-text">数仓侧准备查询模板和输出字段，Provider 在资产页登记 `queryTemplateId` 与奖励节点信息。</div>
            </div>
            <div class="help-item">
              <div class="help-title">2. 定义准入规则</div>
              <div class="help-text">在“合约管理”创建 Policy Definition 与 Contract Definition；这些定义会持久化到 `tds-edc-postgres`，不会因重启丢失。</div>
            </div>
            <div class="help-item">
              <div class="help-title">3. 拉目录并谈判</div>
              <div class="help-text">Consumer 拉取目录、选择 Offer、发起 ContractRequest，拿到 Agreement 后转入传输。</div>
            </div>
            <div class="help-item">
              <div class="help-title">4. 传输与审计</div>
              <div class="help-text">传输页可查看 EDC 状态，本地审计、链上状态与 Token 台账在“链上治理”和“Token 激励”页核查。</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">关键概念速览</h3>
              <p class="panel-subtitle">运营第一次上手时，先把这 4 个概念弄清楚，后面的资产、策略和合同就不会串线。</p>
            </div>
            <el-button plain @click="$router.push('/api-center')">去接口总览</el-button>
          </div>
          <div class="help-list">
            <div v-for="item in quickGuides" :key="item.title" class="help-item">
              <div class="help-title">{{ item.title }}</div>
              <div class="help-text">{{ item.text }}</div>
            </div>
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">最近传输</h3>
              <p class="panel-subtitle">优先关注未完成和异常状态，避免协议已完成但数据面没有真正落地。</p>
            </div>
            <el-button plain @click="$router.push('/transfers')">进入传输页</el-button>
          </div>

          <el-table :data="recentTransfers" stripe>
            <el-table-column prop="@id" label="传输 ID" min-width="220" show-overflow-tooltip />
            <el-table-column prop="assetId" label="资产 ID" min-width="180" show-overflow-tooltip />
            <el-table-column prop="contractId" label="协议 ID" min-width="180" show-overflow-tooltip />
            <el-table-column prop="type" label="角色" width="100" />
            <el-table-column prop="state" label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="transferStateType(row.state)">{{ row.state || '-' }}</el-tag>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!loading && !recentTransfers.length" description="暂无传输记录" />
          <div class="table-note">如果这里长期只有 REQUESTED / PROVISIONING，优先检查对端 DSP 地址、接收端 URL 和 Data Plane 日志。</div>
        </div>
      </article>
    </section>
  </div>
</template>
