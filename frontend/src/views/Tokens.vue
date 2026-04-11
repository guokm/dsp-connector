<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { extractError, getTdsToken, listTdsTokens } from '../api/edc'

const loading = ref(false)
const filter = ref({
  nodeAddress: '',
  limit: 20,
})
const tokenData = ref({
  nodeAddress: '',
  balance: null,
  recentRewards: [],
})
const featureDisabled = ref(false)
const disabledReason = ref('')

const totalReward = computed(() => tokenData.value.recentRewards.reduce((sum, item) => sum + Number(item.rewardAmount || 0), 0))
const totalBytes = computed(() => tokenData.value.recentRewards.reduce((sum, item) => sum + Number(item.dataSizeBytes || 0), 0))
const confirmedCount = computed(() => tokenData.value.recentRewards.filter((item) => ['CONFIRMED', 'LOCAL_RECORDED'].includes(item.status)).length)

function formatBytes(bytes) {
  if (!bytes && bytes !== 0) return '-'
  if (bytes < 1024) return `${bytes} B`
  if (bytes < 1024 * 1024) return `${(bytes / 1024).toFixed(1)} KB`
  return `${(bytes / 1024 / 1024).toFixed(2)} MB`
}

function statusType(status) {
  if (status === 'CONFIRMED' || status === 'LOCAL_RECORDED') return 'success'
  if (status === 'FAILED') return 'danger'
  return 'warning'
}

async function load() {
  loading.value = true
  try {
    tokenData.value = await listTdsTokens(filter.value.nodeAddress, filter.value.limit)
    featureDisabled.value = tokenData.value?.enabled === false
    disabledReason.value = tokenData.value?.message || ''
  } catch (error) {
    if (error?.response?.status === 503) {
      featureDisabled.value = true
      disabledReason.value = extractError(error)
      tokenData.value = { nodeAddress: '', balance: null, recentRewards: [] }
    } else {
      ElMessage.error(`读取 Token 台账失败: ${extractError(error)}`)
    }
  } finally {
    loading.value = false
  }
}

async function loadSingle() {
  if (!filter.value.nodeAddress) {
    await load()
    return
  }

  loading.value = true
  try {
    tokenData.value = await getTdsToken(filter.value.nodeAddress)
    featureDisabled.value = tokenData.value?.enabled === false
    disabledReason.value = tokenData.value?.message || ''
  } catch (error) {
    if (error?.response?.status === 503) {
      featureDisabled.value = true
      disabledReason.value = extractError(error)
      tokenData.value = { nodeAddress: '', balance: null, recentRewards: [] }
    } else {
      ElMessage.error(`读取节点 Token 信息失败: ${extractError(error)}`)
    }
  } finally {
    loading.value = false
  }
}

onMounted(load)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Token Ledger</span>
      <h2 class="page-title">让激励有台账、可回放、能对账，而不是只在链上“猜余额”</h2>
      <p class="page-description">
        Token 激励页读取的是管理 API 聚合后的结果。既能看链上余额，也能看本地台账、奖励 ID、数据量和交易状态，方便财务、运维和业务团队一起核账。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="loadSingle">按节点查询</el-button>
        <el-button plain @click="load">查看全量最近奖励</el-button>
      </div>
    </section>

    <section class="panel-grid">
      <article v-if="featureDisabled" class="panel-card" data-span="12">
        <div class="panel-inner">
          <el-alert
            title="Token 模块当前未启用"
            type="warning"
            :closable="false"
            :description="disabledReason || '请先部署 IncentiveToken 合约，并在 config.properties 中打开 tds.token.enabled。'"
          />
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="toolbar">
            <div>
              <h3 class="panel-title">查询条件</h3>
              <p class="panel-subtitle">填写节点地址时会走 `/api/management/tds/tokens/{nodeAddress}`，为空时展示最近奖励列表。</p>
            </div>
            <div class="toolbar-actions">
              <el-input v-model="filter.nodeAddress" placeholder="0x..." style="width: 280px" clearable />
              <el-input-number v-model="filter.limit" :min="1" :max="100" />
              <el-button type="primary" @click="loadSingle">查询</el-button>
            </div>
          </div>
        </div>
      </article>

      <article class="metric-card">
        <div class="metric-label">最近奖励总额</div>
        <div class="metric-value">{{ totalReward }}</div>
        <div class="metric-caption">最近 {{ tokenData.recentRewards.length }} 条记录累计 TDST</div>
      </article>
      <article class="metric-card">
        <div class="metric-label">已确认入账</div>
        <div class="metric-value">{{ confirmedCount }}</div>
        <div class="metric-caption">状态为 `CONFIRMED` 或 `LOCAL_RECORDED` 的奖励记录数</div>
      </article>
      <article class="metric-card">
        <div class="metric-label">覆盖数据量</div>
        <div class="metric-value">{{ formatBytes(totalBytes) }}</div>
        <div class="metric-caption">最近奖励对应的数据传输总量</div>
      </article>
      <article class="metric-card">
        <div class="metric-label">节点余额</div>
        <div class="metric-value">{{ tokenData.balance ?? '-' }}</div>
        <div class="metric-caption">仅在指定节点地址时有意义</div>
      </article>

      <article class="panel-card" data-span="8">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">奖励台账</h3>
              <p class="panel-subtitle">关键字段是 `rewardId`、`contractId`、`dataSizeBytes` 和 `txHash`，这些字段决定幂等结算是否可靠。</p>
            </div>
          </div>

          <el-table :data="tokenData.recentRewards" v-loading="loading" stripe>
            <el-table-column prop="rewardId" label="奖励 ID" min-width="220" show-overflow-tooltip />
            <el-table-column prop="contractId" label="协议 ID" min-width="200" show-overflow-tooltip />
            <el-table-column prop="nodeDid" label="节点 DID" min-width="180" show-overflow-tooltip />
            <el-table-column label="奖励" width="110">
              <template #default="{ row }">+{{ row.rewardAmount }}</template>
            </el-table-column>
            <el-table-column label="数据量" width="120">
              <template #default="{ row }">{{ formatBytes(row.dataSizeBytes) }}</template>
            </el-table-column>
            <el-table-column prop="status" label="状态" width="120">
              <template #default="{ row }">
                <el-tag :type="statusType(row.status)">{{ row.status }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="txHash" label="Tx Hash" min-width="220" show-overflow-tooltip />
          </el-table>
          <el-empty v-if="!loading && !tokenData.recentRewards.length" description="暂无 Token 奖励记录" />
        </div>
      </article>

      <article class="panel-card" data-span="4">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">核账建议</h3>
              <p class="panel-subtitle">财务或运营按下面顺序排查，效率最高。</p>
            </div>
          </div>
          <div class="help-list">
            <div class="help-item">
              <div class="help-title">先看 rewardId</div>
              <div class="help-text">链模式下一般是 `contractId:nodeAddress`，关链落库模式下会退化成 `contractId:nodeDid`。只要全局唯一即可。</div>
            </div>
            <div class="help-item">
              <div class="help-title">再核对数据量</div>
              <div class="help-text">`dataSizeBytes` 要和传输审计页的 `dataSizeBytes` 对得上，否则奖励基数不可信。</div>
            </div>
            <div class="help-item">
              <div class="help-title">最后看链上结果</div>
              <div class="help-text">`txHash` 为 `CHAIN_ERROR:*` 代表本地已记账但链上写入失败，需要补偿处理。</div>
            </div>
            <div class="help-item">
              <div class="help-title">余额是最终口径</div>
              <div class="help-text">指定节点地址后返回的 `balance` 是链上余额，适合做最终核验。</div>
            </div>
          </div>
        </div>
      </article>
    </section>
  </div>
</template>
