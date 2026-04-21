<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  extractError,
  getNegotiation,
  getTransfer,
  listConsumerExchangeEvents,
  listProviderExchangeEvents,
} from '../api/edc'

const route = useRoute()

const loading = ref(false)
const consumerNegotiation = ref(null)
const consumerTransfer = ref(null)
const providerEvents = ref([])
const consumerEvents = ref([])
const providerEventQuery = ref({})
const consumerEventQuery = ref({})
const currentPage = ref(1)
const pageSize = 10
const detailVisible = ref(false)
const selectedRow = ref(null)
const providerTotal = ref(0)
const consumerTotal = ref(0)
const lookupNotices = ref([])

const filters = ref(defaultFilters())

function defaultFilters() {
  return {
    negotiationId: `${route.query.negotiationId || ''}`.trim(),
    transferId: `${route.query.transferId || ''}`.trim(),
    contractId: `${route.query.contractId || ''}`.trim(),
    assetId: `${route.query.assetId || ''}`.trim(),
    side: `${route.query.side || 'ALL'}`.trim() || 'ALL',
  }
}

const resolvedIds = computed(() => {
  const negotiationId = firstNonBlank(
    filters.value.negotiationId,
    consumerNegotiation.value?.['@id'],
    consumerNegotiation.value?.id,
    extractEventField(consumerEvents.value, 'negotiationId', ['NEGOTIATION']),
  )
  const transferId = firstNonBlank(
    filters.value.transferId,
    consumerTransfer.value?.['@id'],
    consumerTransfer.value?.id,
    extractEventField(consumerEvents.value, 'transferId', ['TRANSFER', 'SETTLEMENT', 'REWARD']),
    extractEventField(providerEvents.value, 'transferId', ['TRANSFER', 'SETTLEMENT', 'REWARD']),
  )
  const contractId = firstNonBlank(
    filters.value.contractId,
    consumerNegotiation.value?.contractAgreementId,
    consumerNegotiation.value?.contractAgreement?.id,
    consumerTransfer.value?.contractId,
    extractEventField(consumerEvents.value, 'contractId', ['TRANSFER', 'NEGOTIATION', 'SETTLEMENT', 'REWARD']),
    extractEventField(providerEvents.value, 'contractId', ['TRANSFER', 'NEGOTIATION', 'SETTLEMENT', 'REWARD']),
  )
  const assetId = firstNonBlank(
    filters.value.assetId,
    consumerTransfer.value?.assetId,
    consumerNegotiation.value?.assetId,
    consumerNegotiation.value?.contractAgreement?.assetId,
    extractEventField(consumerEvents.value, 'assetId', ['TRANSFER', 'NEGOTIATION', 'SETTLEMENT', 'REWARD']),
    extractEventField(providerEvents.value, 'assetId', ['TRANSFER', 'NEGOTIATION', 'SETTLEMENT', 'REWARD']),
  )
  return { negotiationId, transferId, contractId, assetId }
})

const mergedEvents = computed(() => {
  const providerItems = (providerEvents.value || []).map((item) => ({
    ...item,
    side: 'PROVIDER',
    sideLabel: 'Provider',
  }))
  const consumerItems = (consumerEvents.value || []).map((item) => ({
    ...item,
    side: 'CONSUMER',
    sideLabel: 'Consumer',
  }))

  return [...providerItems, ...consumerItems]
    .sort((left, right) => toTimestamp(right.createTime) - toTimestamp(left.createTime))
})

const filteredEvents = computed(() => {
  const side = `${filters.value.side || 'ALL'}`.toUpperCase()
  if (side === 'ALL') {
    return mergedEvents.value
  }
  return mergedEvents.value.filter((item) => item.side === side)
})
const totalCount = computed(() => {
  const side = `${filters.value.side || 'ALL'}`.toUpperCase()
  if (side === 'PROVIDER') return providerTotal.value
  if (side === 'CONSUMER') return consumerTotal.value
  return providerTotal.value + consumerTotal.value
})

const summaryText = computed(() => {
  const total = totalCount.value
  const providerCount = providerTotal.value
  const consumerCount = consumerTotal.value
  return `共 ${total} 条事件，Provider ${providerCount} 条，Consumer ${consumerCount} 条`
})

const querySummary = computed(() => {
  const parts = []
  if (resolvedIds.value.negotiationId) parts.push(`谈判=${resolvedIds.value.negotiationId}`)
  if (resolvedIds.value.transferId) parts.push(`传输=${resolvedIds.value.transferId}`)
  if (resolvedIds.value.contractId) parts.push(`合同=${resolvedIds.value.contractId}`)
  if (resolvedIds.value.assetId) parts.push(`资产=${resolvedIds.value.assetId}`)
  return parts.length ? parts.join(' / ') : '当前展示最近交换事件'
})

const providerQueryText = computed(() => describeQuery('Provider', providerEventQuery.value))
const consumerQueryText = computed(() => describeQuery('Consumer', consumerEventQuery.value))

async function load(page = currentPage.value) {
  loading.value = true
  detailVisible.value = false
  selectedRow.value = null
  providerEvents.value = []
  consumerEvents.value = []
  providerEventQuery.value = {}
  consumerEventQuery.value = {}
  consumerNegotiation.value = null
  consumerTransfer.value = null
  providerTotal.value = 0
  consumerTotal.value = 0
  lookupNotices.value = []

  try {
    const consumerQuery = buildConsumerEventQuery(page)
    const initialProviderQuery = buildProviderEventQuery(page)
    consumerEventQuery.value = consumerQuery
    providerEventQuery.value = initialProviderQuery

    const [providerEventsResult, consumerEventsResult] = await Promise.allSettled([
      listProviderExchangeEvents(initialProviderQuery),
      listConsumerExchangeEvents(consumerQuery),
    ])

    let nextProviderEvents = providerEventsResult.status === 'fulfilled'
      ? (providerEventsResult.value?.items || [])
      : []
    let nextConsumerEvents = consumerEventsResult.status === 'fulfilled'
      ? (consumerEventsResult.value?.items || [])
      : []
    providerTotal.value = providerEventsResult.status === 'fulfilled' ? Number(providerEventsResult.value?.total || 0) : 0
    consumerTotal.value = consumerEventsResult.status === 'fulfilled' ? Number(consumerEventsResult.value?.total || 0) : 0

    if (providerEventsResult.status === 'rejected') {
      ElMessage.warning(`读取 Provider 交换日志失败: ${extractError(providerEventsResult.reason)}`)
    }
    if (consumerEventsResult.status === 'rejected') {
      ElMessage.warning(`读取 Consumer 交换日志失败: ${extractError(consumerEventsResult.reason)}`)
    }

    await enrichManagementDetails(nextProviderEvents, nextConsumerEvents)

    const bridgedAssetId = firstNonBlank(
      resolvedIds.value.assetId,
      extractEventField(nextConsumerEvents, 'assetId', ['TRANSFER', 'NEGOTIATION', 'SETTLEMENT', 'REWARD']),
      extractEventField(nextProviderEvents, 'assetId', ['TRANSFER', 'NEGOTIATION', 'SETTLEMENT', 'REWARD']),
    )

    if (bridgedAssetId && !initialProviderQuery.assetId) {
      const providerBridgeQuery = { assetId: bridgedAssetId, offset: (page - 1) * pageSize, limit: pageSize }
      const providerBridgeResult = await listProviderExchangeEvents(providerBridgeQuery)
      if ((providerBridgeResult?.items || []).length >= nextProviderEvents.length) {
        nextProviderEvents = providerBridgeResult?.items || []
        providerTotal.value = Number(providerBridgeResult?.total || providerTotal.value)
        providerEventQuery.value = providerBridgeQuery
      }
    }

    if (bridgedAssetId && !consumerQuery.assetId && !nextConsumerEvents.length) {
      const consumerBridgeQuery = { assetId: bridgedAssetId, offset: (page - 1) * pageSize, limit: pageSize }
      const consumerBridgeResult = await listConsumerExchangeEvents(consumerBridgeQuery)
      if ((consumerBridgeResult?.items || []).length > nextConsumerEvents.length) {
        nextConsumerEvents = consumerBridgeResult?.items || []
        consumerTotal.value = Number(consumerBridgeResult?.total || consumerTotal.value)
        consumerEventQuery.value = consumerBridgeQuery
      }
    }

    providerEvents.value = nextProviderEvents
    consumerEvents.value = nextConsumerEvents
    addEmptyTraceNotice(nextProviderEvents, nextConsumerEvents)
    currentPage.value = page
  } catch (error) {
    ElMessage.error(`读取交换追踪失败: ${extractError(error)}`)
  } finally {
    loading.value = false
  }
}

function resetFilters() {
  filters.value = {
    negotiationId: '',
    transferId: '',
    contractId: '',
    assetId: '',
    side: 'ALL',
  }
  currentPage.value = 1
  load(1)
}

function buildConsumerEventQuery(page = currentPage.value) {
  const offset = (page - 1) * pageSize
  const limit = pageSize
  if (resolvedIds.value.contractId) {
    return { contractId: resolvedIds.value.contractId, offset, limit }
  }
  if (resolvedIds.value.negotiationId) {
    return { negotiationId: resolvedIds.value.negotiationId, offset, limit }
  }
  if (resolvedIds.value.transferId) {
    return { transferId: resolvedIds.value.transferId, offset, limit }
  }
  if (resolvedIds.value.assetId) {
    return { assetId: resolvedIds.value.assetId, offset, limit }
  }
  return { offset, limit }
}

function buildProviderEventQuery(page = currentPage.value) {
  const offset = (page - 1) * pageSize
  const limit = pageSize
  const bridgeAssetId = firstNonBlank(
    resolvedIds.value.assetId,
    consumerTransfer.value?.assetId,
    consumerNegotiation.value?.assetId,
    consumerNegotiation.value?.contractAgreement?.assetId,
  )
  if (bridgeAssetId) {
    return { assetId: bridgeAssetId, offset, limit }
  }
  if (filters.value.assetId) {
    return { assetId: filters.value.assetId, offset, limit }
  }
  if (filters.value.contractId) {
    return { contractId: filters.value.contractId, offset, limit }
  }
  if (filters.value.negotiationId) {
    return { negotiationId: filters.value.negotiationId, offset, limit }
  }
  if (filters.value.transferId) {
    return { transferId: filters.value.transferId, offset, limit }
  }
  return { offset, limit }
}

function openDetail(row) {
  selectedRow.value = row
  detailVisible.value = true
}

function handlePageChange(page) {
  load(page)
}

async function enrichManagementDetails(providerItems, consumerItems) {
  const events = [...(providerItems || []), ...(consumerItems || [])]
  const shouldFetchNegotiation = shouldFetchDetail(filters.value.negotiationId, 'negotiationId', events)
  const shouldFetchTransfer = shouldFetchDetail(filters.value.transferId, 'transferId', events)

  if (!shouldFetchNegotiation && !shouldFetchTransfer) {
    return
  }

  const [negotiationResult, transferResult] = await Promise.allSettled([
    shouldFetchNegotiation ? getNegotiation(filters.value.negotiationId) : Promise.resolve(null),
    shouldFetchTransfer ? getTransfer(filters.value.transferId) : Promise.resolve(null),
  ])

  consumerNegotiation.value = negotiationResult.status === 'fulfilled' ? negotiationResult.value : null
  consumerTransfer.value = transferResult.status === 'fulfilled' ? transferResult.value : null

  handleLookupFailure('谈判', filters.value.negotiationId, negotiationResult)
  handleLookupFailure('传输', filters.value.transferId, transferResult)
}

function shouldFetchDetail(id, key, events) {
  const normalizedId = `${id || ''}`.trim()
  if (!normalizedId) {
    return false
  }

  return (events || []).some((item) => `${item?.[key] || ''}`.trim() === normalizedId)
}

function handleLookupFailure(label, id, result) {
  if (!id || result.status !== 'rejected') {
    return
  }

  if (isNotFoundError(result.reason)) {
    lookupNotices.value.push(`${label} ID ${id} 不存在，已继续按该 ID 查询交换日志。`)
    return
  }

  ElMessage.warning(`读取${label}详情失败: ${extractError(result.reason)}`)
}

function isNotFoundError(error) {
  return Number(error?.response?.status) === 404
}

function addEmptyTraceNotice(providerItems, consumerItems) {
  if ((providerItems || []).length || (consumerItems || []).length) {
    return
  }

  const query = firstNonBlank(
    filters.value.negotiationId && `谈判 ID ${filters.value.negotiationId}`,
    filters.value.transferId && `传输 ID ${filters.value.transferId}`,
    filters.value.contractId && `合同 ID ${filters.value.contractId}`,
    filters.value.assetId && `资产 ID ${filters.value.assetId}`,
  )

  if (query) {
    lookupNotices.value.push(`${query} 没有匹配到交换事件，请确认输入的是实际生成的 ID。`)
  }
}

function rowIndex(index) {
  return (currentPage.value - 1) * pageSize + index + 1
}

function stateTagType(state) {
  const normalized = `${state || ''}`.toUpperCase()
  if (['FINALIZED', 'COMPLETED', 'VERIFIED', 'AGREED', 'RECORDED', 'CONFIRMED', 'ANCHORED', 'LOCAL_RECORDED'].includes(normalized)) return 'success'
  if (['REQUESTED', 'INITIATED', 'STARTUP_REQUESTED', 'STARTING_REQUESTED', 'COMPLETING_REQUESTED', 'INITIAL'].includes(normalized)) return 'info'
  if (['PROVISIONING', 'SUSPENDED', 'PENDING'].includes(normalized)) return 'warning'
  if (['TERMINATED', 'FAILED', 'ERROR', 'SKIPPED'].includes(normalized)) return 'danger'
  return 'info'
}

function formatValue(value) {
  return value || '-'
}

function formatTime(value) {
  if (!value) return '-'
  const timestamp = toTimestamp(value)
  if (!timestamp) return value
  return new Date(timestamp).toLocaleString('zh-CN', { hour12: false })
}

function formatJson(value) {
  if (!value) return ''
  if (typeof value === 'string') return value
  return JSON.stringify(value, null, 2)
}

function toTimestamp(value) {
  const timestamp = Date.parse(value || '')
  return Number.isNaN(timestamp) ? 0 : timestamp
}

function firstNonBlank(...values) {
  return values.find((value) => `${value || ''}`.trim()) || ''
}

function extractEventField(items, key, preferredPhases = []) {
  const list = Array.isArray(items) ? items : []
  for (const phase of preferredPhases) {
    const value = firstNonBlank(...list
      .filter((item) => `${item?.phase || ''}`.toUpperCase() === `${phase || ''}`.toUpperCase())
      .map((item) => item?.[key]))
    if (value) {
      return value
    }
  }
  return firstNonBlank(...list.map((item) => item?.[key]))
}

function formatNode(item) {
  return [formatValue(item.phase), formatValue(item.eventType)].join(' / ')
}

function formatConnector(item) {
  return firstNonBlank(item.connectorName, item.connectorId, item.localParticipantId, '-')
}

function formatUsers(item) {
  const publisher = firstNonBlank(item.publisherUserId, '-')
  const requester = firstNonBlank(item.requesterUserId, '-')
  return `${publisher} -> ${requester}`
}

function formatBriefMessage(item) {
  return firstNonBlank(item.message, item.errorDetail, '-')
}

function describeQuery(label, query) {
  const entries = Object.entries(query || {}).filter(([key, value]) => !['limit', 'offset'].includes(key) && `${value || ''}`.trim())
  if (!entries.length) {
    return `${label} 当前页 ${query?.limit || pageSize} 条`
  }
  const [key, value] = entries[0]
  return `${label} 按 ${key} = ${value}`
}

onMounted(load)
</script>

<template>
  <div class="view-shell" v-loading="loading">
    <section class="page-banner">
      <span class="page-kicker">Exchange Trace</span>
      <h2 class="page-title">交换追踪列表</h2>
      <p class="page-description">
        一行就是一个关键节点。输入谈判 ID、传输 ID、合同 ID 或资产 ID 中任意一个，就能把 Provider 和 Consumer 的交换日志拉成一个可翻页列表。
      </p>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">查询条件</h3>
              <p class="panel-subtitle">推荐优先填传输 ID 或资产 ID；如果不填，页面会展示最近事件。</p>
            </div>
            <div class="toolbar">
              <el-button type="primary" @click="load(1)">查询</el-button>
              <el-button plain @click="resetFilters">重置</el-button>
            </div>
          </div>

          <div class="trace-filter-grid">
            <el-input v-model="filters.negotiationId" placeholder="合同谈判 ID" clearable />
            <el-input v-model="filters.transferId" placeholder="传输 ID" clearable />
            <el-input v-model="filters.contractId" placeholder="合同协议 ID" clearable />
            <el-input v-model="filters.assetId" placeholder="资产 ID" clearable />
            <el-select v-model="filters.side" placeholder="侧别">
              <el-option label="全部" value="ALL" />
              <el-option label="Provider" value="PROVIDER" />
              <el-option label="Consumer" value="CONSUMER" />
            </el-select>
            <div class="trace-page-hint">每页固定展示 10 条</div>
          </div>

          <div class="trace-summary">
            <span class="chip">{{ summaryText }}</span>
            <span class="chip">{{ querySummary }}</span>
            <span class="chip">{{ providerQueryText }}</span>
            <span class="chip">{{ consumerQueryText }}</span>
          </div>

          <div v-if="lookupNotices.length" class="trace-notices">
            <el-alert
              v-for="notice in lookupNotices"
              :key="notice"
              :title="notice"
              type="warning"
              :closable="false"
              show-icon
            />
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">交换事件列表</h3>
              <p class="panel-subtitle">重点看时间、侧别、节点、状态、资产、合同、传输和错误信息。</p>
            </div>
          </div>

          <el-empty
            v-if="!filteredEvents.length"
            description="当前条件下没有查到交换事件，可以换一个传输 ID、合同 ID 或资产 ID 再试。"
          />

          <template v-else>
            <el-table :data="filteredEvents" border stripe size="small" class="trace-table">
              <el-table-column label="#" width="70">
                <template #default="scope">
                  {{ rowIndex(scope.$index) }}
                </template>
              </el-table-column>
              <el-table-column label="时间" min-width="170">
                <template #default="{ row }">
                  {{ formatTime(row.createTime) }}
                </template>
              </el-table-column>
              <el-table-column label="侧别" width="110">
                <template #default="{ row }">
                  <el-tag :type="row.side === 'PROVIDER' ? 'success' : 'primary'">{{ row.sideLabel }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column label="节点" min-width="180" show-overflow-tooltip>
                <template #default="{ row }">
                  {{ formatNode(row) }}
                </template>
              </el-table-column>
              <el-table-column label="状态" width="140">
                <template #default="{ row }">
                  <el-tag :type="stateTagType(row.state)">{{ formatValue(row.state) }}</el-tag>
                </template>
              </el-table-column>
              <el-table-column prop="assetId" label="资产 ID" min-width="220" show-overflow-tooltip />
              <el-table-column prop="contractId" label="合同 ID" min-width="220" show-overflow-tooltip />
              <el-table-column prop="transferId" label="传输 ID" min-width="220" show-overflow-tooltip />
              <el-table-column label="发布 Connector" min-width="180" show-overflow-tooltip>
                <template #default="{ row }">
                  {{ formatConnector(row) }}
                </template>
              </el-table-column>
              <el-table-column label="发布/申请用户" min-width="180" show-overflow-tooltip>
                <template #default="{ row }">
                  {{ formatUsers(row) }}
                </template>
              </el-table-column>
              <el-table-column label="说明" min-width="260" show-overflow-tooltip>
                <template #default="{ row }">
                  {{ formatBriefMessage(row) }}
                </template>
              </el-table-column>
              <el-table-column label="详情" width="100" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" @click="openDetail(row)">查看</el-button>
                </template>
              </el-table-column>
            </el-table>

            <div class="table-footer">
              <el-pagination
                background
                :current-page="currentPage"
                :page-size="pageSize"
                layout="total, prev, pager, next"
                :total="totalCount"
                @current-change="handlePageChange"
              />
            </div>
          </template>
        </div>
      </article>
    </section>

    <el-drawer v-model="detailVisible" title="事件详情" size="42%">
      <template v-if="selectedRow">
        <el-descriptions :column="1" border size="small">
          <el-descriptions-item label="时间">{{ formatTime(selectedRow.createTime) }}</el-descriptions-item>
          <el-descriptions-item label="侧别">{{ selectedRow.sideLabel }}</el-descriptions-item>
          <el-descriptions-item label="节点">{{ formatNode(selectedRow) }}</el-descriptions-item>
          <el-descriptions-item label="状态">{{ formatValue(selectedRow.state) }}</el-descriptions-item>
          <el-descriptions-item label="谈判 ID">{{ formatValue(selectedRow.negotiationId) }}</el-descriptions-item>
          <el-descriptions-item label="合同 ID">{{ formatValue(selectedRow.contractId) }}</el-descriptions-item>
          <el-descriptions-item label="传输 ID">{{ formatValue(selectedRow.transferId) }}</el-descriptions-item>
          <el-descriptions-item label="资产 ID">{{ formatValue(selectedRow.assetId) }}</el-descriptions-item>
          <el-descriptions-item label="发布 Connector">{{ formatConnector(selectedRow) }}</el-descriptions-item>
          <el-descriptions-item label="本地 Participant">{{ formatValue(selectedRow.localParticipantId) }}</el-descriptions-item>
          <el-descriptions-item label="本地 DID">{{ formatValue(selectedRow.localNodeDid) }}</el-descriptions-item>
          <el-descriptions-item label="对端 Participant">{{ formatValue(selectedRow.counterPartyId) }}</el-descriptions-item>
          <el-descriptions-item label="对端地址">{{ formatValue(selectedRow.counterPartyAddress) }}</el-descriptions-item>
          <el-descriptions-item label="回调地址">{{ formatValue(selectedRow.callbackAddress) }}</el-descriptions-item>
          <el-descriptions-item label="发布用户">{{ formatValue(selectedRow.publisherUserId) }}</el-descriptions-item>
          <el-descriptions-item label="申请用户">{{ formatValue(selectedRow.requesterUserId) }}</el-descriptions-item>
          <el-descriptions-item label="审批单">{{ formatValue(selectedRow.approvalTicket) }}</el-descriptions-item>
          <el-descriptions-item label="业务用途">{{ formatValue(selectedRow.usagePurpose) }}</el-descriptions-item>
          <el-descriptions-item label="说明">{{ formatValue(selectedRow.message) }}</el-descriptions-item>
          <el-descriptions-item label="错误详情">{{ formatValue(selectedRow.errorDetail) }}</el-descriptions-item>
        </el-descriptions>

        <pre v-if="selectedRow.detail" class="trace-detail">{{ formatJson(selectedRow.detail) }}</pre>
      </template>
    </el-drawer>
  </div>
</template>

<style scoped>
.trace-filter-grid {
  display: grid;
  grid-template-columns: repeat(6, minmax(0, 1fr));
  gap: 12px;
}

.trace-summary {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 14px;
}

.trace-page-hint {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 40px;
  padding: 0 14px;
  border-radius: 14px;
  background: rgba(15, 71, 55, 0.08);
  color: #35584d;
  font-size: 13px;
}

.trace-notices {
  display: grid;
  gap: 8px;
  margin-top: 12px;
}

.trace-table {
  margin-top: 8px;
}

.table-footer {
  display: flex;
  justify-content: flex-end;
  margin-top: 16px;
}

.trace-detail {
  margin-top: 16px;
  padding: 12px;
  border-radius: 14px;
  background: rgba(21, 32, 29, 0.06);
  color: var(--tds-ink);
  font-size: 12px;
  line-height: 1.6;
  overflow-x: auto;
}

@media (max-width: 1280px) {
  .trace-filter-grid {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

@media (max-width: 900px) {
  .trace-filter-grid {
    grid-template-columns: 1fr;
  }

  .table-footer {
    justify-content: center;
  }
}
</style>
