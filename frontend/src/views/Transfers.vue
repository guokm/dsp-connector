<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  DEFAULT_PROVIDER_DSP_ADDRESS,
  buildTransferRequestPayload,
  extractError,
  getTdsBusinessTransfer,
  getTdsContract,
  getTdsTransfer,
  getTransfer,
  initiateTransfer,
  listNegotiations,
  listTransfersPage,
  recordTransferBusinessContext,
} from '../api/edc'

const loading = ref(false)
const transfers = ref([])
const negotiations = ref([])
const dialogVisible = ref(false)
const detailVisible = ref(false)
const detailData = ref(null)
const auditData = ref(null)
const contractAudit = ref(null)
const businessData = ref(null)
const detailTab = ref('runtime')
const pollingId = ref(null)
const currentPage = ref(1)
const pageSize = 10
const hasNextPage = ref(false)
const pageCount = computed(() => (hasNextPage.value ? currentPage.value + 1 : Math.max(1, currentPage.value)))

const form = ref(defaultForm())

function defaultForm() {
  return {
    agreementId: '',
    assetId: '',
    connectorAddress: DEFAULT_PROVIDER_DSP_ADDRESS,
    destinationUrl: 'http://localhost:9999/receive',
    requesterUserId: '',
    requesterOrgId: '',
    approvalTicket: '',
    usagePurpose: '',
  }
}

const agreementOptions = computed(() => {
  return negotiations.value
    .filter((item) => item.contractAgreementId)
    .map((item) => ({
      label: `${item.contractAgreementId} · ${item.state || 'UNKNOWN'}`,
      value: item.contractAgreementId,
      counterPartyAddress: item.counterPartyAddress,
      negotiationId: item['@id'],
      state: item.state,
    }))
})

const payloadPreview = computed(() => buildTransferRequestPayload({
  assetId: form.value.assetId || 'asset-customer-risk-daily',
  contractId: form.value.agreementId || 'agreement-id-here',
  connectorAddress: form.value.connectorAddress,
  destinationUrl: form.value.destinationUrl,
  requesterUserId: form.value.requesterUserId,
  requesterOrgId: form.value.requesterOrgId,
  approvalTicket: form.value.approvalTicket,
  usagePurpose: form.value.usagePurpose,
}))

watch(() => form.value.agreementId, (agreementId) => {
  const selected = agreementOptions.value.find((item) => item.value === agreementId)
  if (selected?.counterPartyAddress) {
    form.value.connectorAddress = selected.counterPartyAddress
  }
})

async function load(page = currentPage.value) {
  loading.value = true
  const [transferResult, negotiationResult] = await Promise.allSettled([
    listTransfersPage((page - 1) * pageSize, pageSize),
    listNegotiations(0, 200),
  ])

  transfers.value = transferResult.status === 'fulfilled' ? transferResult.value.items || [] : []
  negotiations.value = negotiationResult.status === 'fulfilled' ? negotiationResult.value : []
  currentPage.value = page
  hasNextPage.value = transferResult.status === 'fulfilled' ? !!transferResult.value.hasNext : false
  loading.value = false
}

async function openDialog() {
  await load()
  dialogVisible.value = true
}

async function startTransfer() {
  if (!form.value.agreementId || !form.value.assetId) {
    ElMessage.warning('协议 ID 和资产 ID 必填。')
    return
  }

  try {
    const runtimeResult = await initiateTransfer(payloadPreview.value)
    const transferId = runtimeResult?.['@id'] || runtimeResult?.id || runtimeResult

    if (transferId) {
      try {
        await recordTransferBusinessContext({
          transferId,
          contractId: form.value.agreementId,
          assetId: form.value.assetId,
          requesterUserId: form.value.requesterUserId,
          requesterOrgId: form.value.requesterOrgId,
          approvalTicket: form.value.approvalTicket,
          usagePurpose: form.value.usagePurpose,
        })
      } catch (contextError) {
        ElMessage.warning(`传输已提交，但业务台账补录失败: ${extractError(contextError)}`)
      }
    }

    ElMessage.success(`传输请求已提交${transferId ? `，Transfer ID: ${transferId}` : ''}。`)
    dialogVisible.value = false
    form.value = defaultForm()
    await load()
    startPolling()
  } catch (error) {
    ElMessage.error(`发起传输失败: ${extractError(error)}`)
  }
}

async function showDetail(id, contractId) {
  detailTab.value = 'runtime'
  detailData.value = null
  auditData.value = null
  contractAudit.value = null
  businessData.value = null

  try {
    detailData.value = await getTransfer(id)
  } catch (error) {
    ElMessage.error(`读取传输详情失败: ${extractError(error)}`)
    return
  }

  try {
    auditData.value = await getTdsTransfer(id)
  } catch {
    auditData.value = { error: '当前未找到本地审计记录，可能传输尚未完成或审计未开启。' }
  }

  if (contractId) {
    try {
      contractAudit.value = await getTdsContract(contractId)
    } catch {
      contractAudit.value = { error: '当前未找到链上或本地合同审计数据。' }
    }
  }

  try {
    businessData.value = await getTdsBusinessTransfer(id)
  } catch {
    businessData.value = { error: '当前未找到业务台账，可能是老任务，或发起传输后没有补录平台申请信息。' }
  }

  detailVisible.value = true
}

function startPolling() {
  if (pollingId.value) return
  pollingId.value = window.setInterval(async () => {
    await load()
    const activeTransfers = transfers.value.filter((item) => !['COMPLETED', 'TERMINATED', 'ERROR'].includes(item.state))
    if (!activeTransfers.length) {
      stopPolling()
    }
  }, 4000)
}

function stopPolling() {
  if (pollingId.value) {
    window.clearInterval(pollingId.value)
    pollingId.value = null
  }
}

function handlePageChange(page) {
  load(page)
}

function stateType(state) {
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

function formatBytes(bytes) {
  if (!bytes && bytes !== 0) return '-'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(2)} MB`
}

onMounted(load)
onBeforeUnmount(stopPolling)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Transfer Execution</span>
      <h2 class="page-title">把协议真正兑现成数据流，并给每一次交付留下审计证据</h2>
      <p class="page-description">
        传输页连接控制面和数据面。这里发起的每个任务都应该能在运行时状态、本地审计、链上合同和 Token 台账之间互相对上，否则就不算真正交付完成。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="openDialog">发起传输</el-button>
        <el-button plain @click="load">刷新列表</el-button>
      </div>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="8">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">传输记录</h3>
              <p class="panel-subtitle">优先关注没有 `contractId`、长时间停在中间态、完成后没有审计记录、或者缺少业务申请信息的任务。</p>
            </div>
            <span v-if="pollingId" class="status-pill pending">自动轮询中</span>
          </div>

          <el-table :data="transfers" v-loading="loading" stripe>
            <el-table-column prop="@id" label="传输 ID" min-width="220" show-overflow-tooltip />
            <el-table-column prop="assetId" label="资产 ID" min-width="180" show-overflow-tooltip />
            <el-table-column prop="contractId" label="协议 ID" min-width="180" show-overflow-tooltip />
            <el-table-column prop="type" label="角色" width="90" />
            <el-table-column prop="state" label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="stateType(row.state)">{{ row.state || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button type="primary" link @click="showDetail(row['@id'], row.contractId)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!loading && !transfers.length" description="暂无传输记录" />
          <div style="display:flex; justify-content:flex-end; margin-top:16px;">
            <el-pagination
              :current-page="currentPage"
              :page-size="pageSize"
              layout="prev, pager, next"
              :page-count="pageCount"
              @current-change="handlePageChange"
            />
          </div>
          <div class="table-note">如果 Provider 与 Consumer 都在 Docker 中运行，`destinationUrl` 不能再用宿主机 `localhost`，要改成双方都能访问到的地址。</div>
        </div>
      </article>

      <article class="panel-card" data-span="4">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">操作提醒</h3>
              <p class="panel-subtitle">传输失败通常不是一处配置错，而是协议、接收端和数据源三方没有同时对齐。</p>
            </div>
          </div>
          <div class="help-list">
            <div class="help-item">
              <div class="help-title">先拿 Agreement ID</div>
              <div class="help-text">只有谈判进入 `FINALIZED` 或 `AGREED`，才适合进入传输阶段。</div>
            </div>
            <div class="help-item">
              <div class="help-title">核对 Provider DSP 地址</div>
              <div class="help-text">`connectorAddress` 要指向 Consumer 服务端可达的 Provider `/api/protocol/2025-1`；Docker 双节点演示默认是 `tds-edc-connector:8183`，不要再填旧的 `/api/dsp`。</div>
            </div>
            <div class="help-item">
              <div class="help-title">接收端必须可达</div>
              <div class="help-text">`destinationUrl` 必须是 Provider Data Plane 真能访问到的 HTTP 接口。</div>
            </div>
            <div class="help-item">
              <div class="help-title">补齐申请上下文</div>
              <div class="help-text">发起传输时要一并记录申请人、机构、审批单号和使用目的。业务平台后续核查、审批追溯和二次分账都依赖这些字段。</div>
            </div>
            <div class="help-item">
              <div class="help-title">审计要闭环</div>
              <div class="help-text">成功后要在详情页看到运行态、本地审计和合同存证至少两处能互相印证。</div>
            </div>
          </div>
        </div>
      </article>
    </section>

    <el-dialog v-model="dialogVisible" title="发起数据传输" width="920px">
      <div class="panel-grid">
        <article class="panel-card" data-span="7">
          <div class="panel-inner">
            <el-form :model="form" label-width="140px">
              <el-form-item label="协议 ID">
                <el-select v-model="form.agreementId" filterable allow-create placeholder="选择或输入 Agreement ID" style="width: 100%">
                  <el-option
                    v-for="item in agreementOptions"
                    :key="item.value"
                    :label="item.label"
                    :value="item.value"
                  />
                </el-select>
                <div class="form-tip">优先选已 FINALIZED 的谈判结果；选择后会自动回填对端 DSP 地址。</div>
              </el-form-item>
              <el-form-item label="资产 ID">
                <el-input v-model="form.assetId" placeholder="asset-customer-risk-daily" />
              </el-form-item>
              <el-form-item label="Provider DSP">
                <el-input v-model="form.connectorAddress" placeholder="https://provider.example.com/api/protocol/2025-1" />
                <div class="form-tip">推荐直接沿用谈判记录里自动回填的地址；Docker 双节点演示可直接填 `http://tds-edc-connector:8183/api/protocol/2025-1`。如果手填公网地址，确保它是 Provider 经 APISIX 或网关公开出来的 `/api/protocol/2025-1`，不要再用旧的 `/api/dsp`。</div>
              </el-form-item>
              <el-form-item label="接收端 URL">
                <el-input v-model="form.destinationUrl" placeholder="http://consumer-receiver:9999/receive" />
                <div class="form-tip">测试时可用 `python -m http.server` 或自定义接收服务；真正生产环境建议落到应用网关或专门接收服务。</div>
              </el-form-item>
              <el-form-item label="申请账号">
                <el-input v-model="form.requesterUserId" placeholder="user-consumer-007" />
              </el-form-item>
              <el-form-item label="申请机构">
                <el-input v-model="form.requesterOrgId" placeholder="org-consumer" />
              </el-form-item>
              <el-form-item label="审批单号">
                <el-input v-model="form.approvalTicket" placeholder="AP-20260409-0001" />
              </el-form-item>
              <el-form-item label="使用目的">
                <el-input v-model="form.usagePurpose" placeholder="risk-control / operation-analysis" />
                <div class="form-tip">这几项会写入业务台账，用来把“是谁申请用的数据、为什么用、有没有审批”补完整。</div>
              </el-form-item>
            </el-form>
          </div>
        </article>
        <article class="panel-card" data-span="5">
          <div class="panel-inner">
            <div class="panel-heading">
              <div>
                <h3 class="panel-title">请求体预览</h3>
                <p class="panel-subtitle">当前前端直接按这个 JSON 调用 `/api/management/v3/transferprocesses`。</p>
              </div>
            </div>
            <pre class="data-pre">{{ JSON.stringify(payloadPreview, null, 2) }}</pre>
          </div>
        </article>
      </div>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="startTransfer">提交传输</el-button>
      </template>
    </el-dialog>

    <el-drawer v-model="detailVisible" title="传输详情" size="620px">
      <el-tabs v-model="detailTab">
        <el-tab-pane label="运行时" name="runtime">
          <pre class="data-pre">{{ JSON.stringify(detailData, null, 2) }}</pre>
        </el-tab-pane>
        <el-tab-pane label="本地审计" name="audit">
          <div class="inline-metrics" v-if="auditData && !auditData.error">
            <div class="inline-metric">
              <span class="label">数据量</span>
              <span class="value">{{ formatBytes(auditData.dataSizeBytes) }}</span>
            </div>
            <div class="inline-metric">
              <span class="label">状态</span>
              <span class="value">{{ auditData.status || '-' }}</span>
            </div>
          </div>
          <pre class="data-pre">{{ JSON.stringify(auditData, null, 2) }}</pre>
        </el-tab-pane>
        <el-tab-pane label="合同存证" name="contract">
          <pre class="data-pre">{{ JSON.stringify(contractAudit, null, 2) }}</pre>
        </el-tab-pane>
        <el-tab-pane label="业务台账" name="business">
          <pre class="data-pre">{{ JSON.stringify(businessData, null, 2) }}</pre>
        </el-tab-pane>
      </el-tabs>
    </el-drawer>
  </div>
</template>
