<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { discoverTdsNode, extractError, listTdsNodes, syncTdsNodes } from '../api/edc'

const loading = ref(false)
const discovering = ref(false)
const syncing = ref(false)
const nodes = ref([])
const localDid = ref('')
const selectedDid = ref('')
const currentPage = ref(1)
const pageSize = 10
const totalNodes = ref(0)

const filters = ref({
  keyword: '',
  includeInactive: false,
  includeLocal: true,
})

const discoverForm = ref({
  did: '',
})

const totalCount = computed(() => totalNodes.value)
const activeCount = computed(() => nodes.value.filter((item) => item.active !== false).length)
const localCount = computed(() => nodes.value.filter((item) => item.local).length)
const remoteCount = computed(() => nodes.value.filter((item) => !item.local).length)
const selectedNode = computed(() => nodes.value.find((item) => item.did === selectedDid.value) || nodes.value[0] || null)

const integrationSnippet = computed(() => JSON.stringify(buildIntegrationPayload(selectedNode.value), null, 2))

function buildIntegrationPayload(row) {
  const did = row?.did || discoverForm.value.did.trim() || 'did:tds:provider-node-001'
  return {
    catalogRequest: {
      counterPartyDid: did,
    },
    negotiationRequest: {
      providerDid: did,
      offerId: 'policy-id-here',
      assetId: 'asset-id-here',
      callbackUrl: 'https://consumer.example.com/api/protocol/2025-1',
    },
    transferRequest: {
      assetId: 'asset-id-here',
      connectorDid: did,
      destinationUrl: 'http://consumer-host:9999/receive',
      requesterUserId: 'consumer-user-001',
      requesterOrgId: 'consumer-org-001',
      approvalTicket: 'APPROVAL-001',
      usagePurpose: '业务用途',
    },
  }
}

async function load(page = currentPage.value) {
  loading.value = true
  try {
    const result = await listTdsNodes({
      keyword: filters.value.keyword,
      includeInactive: filters.value.includeInactive,
      includeLocal: filters.value.includeLocal,
      offset: (page - 1) * pageSize,
      limit: pageSize,
    })
    nodes.value = result.items || []
    localDid.value = result.localDid || ''
    totalNodes.value = Number(result.total || 0)
    currentPage.value = page
    if (!nodes.value.some((item) => item.did === selectedDid.value)) {
      selectedDid.value = nodes.value[0]?.did || result.localDid || ''
    }
  } catch (error) {
    nodes.value = []
    ElMessage.error(`读取节点目录失败: ${extractError(error)}`)
  } finally {
    loading.value = false
  }
}

async function discoverNodeByDid(did = discoverForm.value.did) {
  const normalizedDid = `${did || ''}`.trim()
  if (!normalizedDid) {
    ElMessage.warning('请先输入要发现的节点 DID。')
    return
  }

  discovering.value = true
  try {
    const result = await discoverTdsNode(normalizedDid)
    selectedDid.value = result.did || normalizedDid
    ElMessage.success(`节点发现成功: ${result.did || normalizedDid}`)
    await load()
  } catch (error) {
    ElMessage.error(`节点发现失败: ${extractError(error)}`)
  } finally {
    discovering.value = false
  }
}

async function syncNodesFromChain() {
  syncing.value = true
  try {
    const result = await syncTdsNodes({
      offset: 0,
      limit: 200,
      includeInactive: filters.value.includeInactive,
    })
    ElMessage.success(`链上同步完成，本次拉取 ${result.syncedCount || 0} 个节点。`)
    await load()
  } catch (error) {
    ElMessage.error(`链上同步失败: ${extractError(error)}`)
  } finally {
    syncing.value = false
  }
}

async function copyText(label, value) {
  const text = `${value || ''}`.trim()
  if (!text) {
    ElMessage.warning(`${label}为空，暂无可复制内容。`)
    return
  }

  try {
    await navigator.clipboard.writeText(text)
    ElMessage.success(`${label}已复制。`)
  } catch {
    ElMessage.error(`复制${label}失败，请检查浏览器剪贴板权限。`)
  }
}

function selectNode(row) {
  selectedDid.value = row?.did || ''
}

function sourceTagType(source) {
  if (`${source || ''}`.includes('LOCAL')) return 'success'
  if (`${source || ''}`.includes('CHAIN')) return 'warning'
  return 'info'
}

function activeTagType(active) {
  return active === false ? 'info' : 'success'
}

function handlePageChange(page) {
  load(page)
}

function searchNodes() {
  load(1)
}

onMounted(load)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Node Directory</span>
      <h2 class="page-title">把其他 Connector 的发现、缓存和对接入参收口到同一个节点目录</h2>
      <p class="page-description">
        节点目录先展示“当前节点 + 本地 did_cache 缓存”，再按 DID 主动发现其他节点。业务系统、产品和运营都可以直接拿这里的 DID 与协议地址做对接，不需要再手工维护一份 DSP 地址表。
      </p>
      <div class="page-actions">
        <el-button type="primary" :loading="discovering" @click="discoverNodeByDid()">按 DID 发现节点</el-button>
        <el-button type="success" plain :loading="syncing" @click="syncNodesFromChain()">同步链上节点</el-button>
        <el-button plain :loading="loading" @click="load">刷新目录</el-button>
      </div>
    </section>

    <section class="metric-grid">
      <article class="metric-card">
        <div class="metric-label">当前节点 DID</div>
        <div class="metric-value metric-value--compact">{{ localDid || '-' }}</div>
        <div class="metric-caption">管理口会优先把本节点补到目录视图里</div>
      </article>
      <article class="metric-card">
        <div class="metric-label">节点数</div>
        <div class="metric-value">{{ totalCount }}</div>
        <div class="metric-caption">当前筛选条件下可见的节点总数</div>
      </article>
      <article class="metric-card">
        <div class="metric-label">活跃节点</div>
        <div class="metric-value">{{ activeCount }}</div>
        <div class="metric-caption">active=true，适合优先作为交换对端</div>
      </article>
      <article class="metric-card">
        <div class="metric-label">远端节点</div>
        <div class="metric-value">{{ remoteCount }}</div>
        <div class="metric-caption">不含本节点的外部 Connector 数量</div>
      </article>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="8" v-loading="loading">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">节点目录</h3>
              <p class="panel-subtitle">支持关键字筛选、失活节点查看、按 DID 单点发现，以及从链上批量同步全部已注册节点。点击任意一行，右侧会同步生成业务 SDK 推荐对接 JSON。</p>
            </div>
          </div>

          <div class="chip-list">
            <span class="chip">本节点: {{ localDid || '-' }}</span>
            <span class="chip">本地节点数: {{ localCount }}</span>
            <span class="chip">来源说明: LOCAL / CACHE / CHAIN_RESOLVE / CHAIN_SYNC</span>
          </div>

          <div class="toolbar-actions node-toolbar">
            <el-input v-model="filters.keyword" placeholder="按 DID / 控制者 / 协议地址搜索" clearable />
            <el-switch v-model="filters.includeInactive" inline-prompt active-text="含失活" inactive-text="仅活跃" />
            <el-switch v-model="filters.includeLocal" inline-prompt active-text="含本地" inactive-text="仅远端" />
            <el-button type="success" plain :loading="syncing" @click="syncNodesFromChain()">链上同步</el-button>
            <el-button type="primary" @click="searchNodes">查询</el-button>
          </div>

          <el-table :data="nodes" stripe @row-click="selectNode">
            <el-table-column prop="did" label="节点 DID" min-width="220" show-overflow-tooltip />
            <el-table-column prop="protocolAddress" label="协议地址" min-width="260" show-overflow-tooltip />
            <el-table-column prop="controller" label="控制者" min-width="180" show-overflow-tooltip />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="activeTagType(row.active)">{{ row.active === false ? 'INACTIVE' : 'ACTIVE' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="来源" width="130">
              <template #default="{ row }">
                <el-tag :type="sourceTagType(row.source)">{{ row.source || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="cachedAt" label="缓存时间" min-width="180" show-overflow-tooltip />
            <el-table-column label="操作" width="320" fixed="right">
              <template #default="{ row }">
                <div class="row-actions">
                  <el-button link type="primary" @click.stop="copyText('DID', row.did)">复制 DID</el-button>
                  <el-button link type="primary" @click.stop="copyText('协议地址', row.protocolAddress || row.serviceEndpoint)">复制地址</el-button>
                  <el-button link type="primary" @click.stop="copyText('对接 JSON', JSON.stringify(buildIntegrationPayload(row), null, 2))">复制对接 JSON</el-button>
                  <el-button link type="success" :loading="discovering" @click.stop="discoverNodeByDid(row.did)">重新发现</el-button>
                </div>
              </template>
            </el-table-column>
          </el-table>
          <div style="display:flex; justify-content:flex-end; margin-top:16px;">
            <el-pagination
              :current-page="currentPage"
              :page-size="pageSize"
              layout="total, prev, pager, next"
              :total="totalCount"
              @current-change="handlePageChange"
            />
          </div>

          <div class="table-note">
            当前目录默认仍然展示本地缓存，但已经支持手工“链上同步”。新节点加入后，可以先同步全链已注册 DID，再按单个 DID 做定点刷新。
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="4">
        <div class="panel-inner discover-panel">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">发现与对接</h3>
              <p class="panel-subtitle">如果只知道对端 DID，在这里输入即可；SDK 会继续拿这个 DID 自动解析目录、谈判和传输所需的协议地址。</p>
            </div>
          </div>

          <div class="discover-stack">
            <el-input v-model="discoverForm.did" placeholder="例如 did:tds:provider-node-001" clearable />
            <el-button type="primary" :loading="discovering" @click="discoverNodeByDid()">发现节点</el-button>
          </div>

          <div class="help-list">
            <div class="help-item">
              <div class="help-title">推荐参与方标识</div>
              <div class="help-text">
                当前底座默认优先用 DID 作为 `counterPartyId/providerId`。如果你的 Connector 配了自定义 participant id，请在业务 SDK 调用里额外显式传入。
              </div>
            </div>
            <div class="help-item">
              <div class="help-title">适用人群</div>
              <div class="help-text">
                产品和运营用它核对节点是否已入链；业务研发用它拿 DID 和协议地址；数仓侧用它确认资产最终会发布到哪个可信节点。
              </div>
            </div>
            <div class="help-item">
              <div class="help-title">缓存口径</div>
              <div class="help-text">
                单点发现和链上同步成功后，结果都会落到 `tds_audit.did_cache`。节点页默认读本地缓存，这样产品、运营、业务研发看到的是同一份目录。
              </div>
            </div>
            <div class="help-item">
              <div class="help-title">链上同步边界</div>
              <div class="help-text">
                当前“同步链上节点”是显式动作，不是后台自动定时任务。这样能避免页面每次打开都直接打链，同时也给运维保留了明确的同步时点。
              </div>
            </div>
          </div>

          <div class="snippet-stack">
            <div class="snippet-title">推荐 SDK 对接 JSON</div>
            <pre class="data-pre">{{ integrationSnippet }}</pre>
          </div>
        </div>
      </article>
    </section>
  </div>
</template>

<style scoped>
.metric-value--compact {
  font-size: 18px;
  line-height: 1.35;
  word-break: break-all;
}

.node-toolbar {
  margin: 18px 0;
}

.node-toolbar :deep(.el-input),
.node-toolbar :deep(.el-input-number) {
  width: 220px;
}

.discover-panel {
  height: 100%;
}

.discover-stack,
.snippet-stack {
  display: grid;
  gap: 12px;
}

.snippet-stack {
  margin-top: 18px;
}

.snippet-title {
  font-size: 13px;
  font-weight: 700;
}

.row-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 10px;
}

@media (max-width: 1280px) {
  .panel-card[data-span="8"],
  .panel-card[data-span="4"] {
    grid-column: span 12;
  }
}

@media (max-width: 900px) {
  .metric-card {
    grid-column: span 12;
  }

  .node-toolbar :deep(.el-input),
  .node-toolbar :deep(.el-input-number) {
    width: 100%;
  }
}
</style>
