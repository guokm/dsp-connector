<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  extractError,
  listTdsWalletSettlements,
  listTdsWallets,
  upsertTdsWallet,
} from '../api/edc'

const loading = ref(false)
const saving = ref(false)
const wallets = ref([])
const settlements = ref([])
const dialogVisible = ref(false)

const filters = ref({
  walletUserId: '',
  connectorDid: '',
  connectorId: '',
})

const form = ref(defaultForm())

function defaultForm() {
  return {
    walletUserId: '',
    walletName: '',
    publisherUserId: '',
    publisherOrgId: '',
    ownerDeptId: '',
    connectorDid: '',
    connectorId: '',
    connectorName: '',
    walletAddress: '',
    walletDid: '',
    settlementRatioBps: 10000,
    status: 'ACTIVE',
  }
}

const totalBalance = computed(() => wallets.value.reduce((sum, item) => sum + Number(item.balance || 0), 0))
const totalSettlement = computed(() => settlements.value.reduce((sum, item) => sum + Number(item.settlementAmount || 0), 0))
const walletRows = computed(() =>
  wallets.value.flatMap((wallet) => {
    const bindings = Array.isArray(wallet.connectorBindings) && wallet.connectorBindings.length
      ? wallet.connectorBindings
      : [null]

    return bindings.map((binding) => ({
      ...wallet,
      connectorDid: binding?.connectorDid || '',
      connectorId: binding?.connectorId || '',
      connectorName: binding?.connectorName || '',
      settlementRatioBps: Number(binding?.settlementRatioBps ?? 10000),
      bindingStatus: binding?.status || wallet.status || 'ACTIVE',
    }))
  }),
)
const totalBindings = computed(() => walletRows.value.length)

async function load() {
  loading.value = true
  const walletParams = {
    walletUserId: filters.value.walletUserId,
    connectorDid: filters.value.connectorDid,
    connectorId: filters.value.connectorId,
    limit: 200,
  }
  const settlementParams = {
    walletUserId: filters.value.walletUserId,
    connectorDid: filters.value.connectorDid,
    connectorId: filters.value.connectorId,
    limit: 200,
  }

  const [walletResult, settlementResult] = await Promise.allSettled([
    listTdsWallets(walletParams),
    listTdsWalletSettlements(settlementParams),
  ])

  wallets.value = walletResult.status === 'fulfilled' ? walletResult.value.items || [] : []
  settlements.value = settlementResult.status === 'fulfilled' ? settlementResult.value.items || [] : []

  if (walletResult.status === 'rejected') {
    ElMessage.error(`读取钱包失败: ${extractError(walletResult.reason)}`)
  }
  if (settlementResult.status === 'rejected') {
    ElMessage.error(`读取分账流水失败: ${extractError(settlementResult.reason)}`)
  }
  loading.value = false
}

async function saveWallet() {
  if (!form.value.walletUserId || (!form.value.connectorDid && !form.value.connectorId)) {
    ElMessage.warning('钱包账号以及 Connector DID 或 Connector 标识必填。')
    return
  }

  saving.value = true
  try {
    await upsertTdsWallet(form.value)
    ElMessage.success('钱包账户已保存。')
    dialogVisible.value = false
    form.value = defaultForm()
    await load()
  } catch (error) {
    ElMessage.error(`保存钱包失败: ${extractError(error)}`)
  } finally {
    saving.value = false
  }
}

function editWallet(row) {
  form.value = {
    walletUserId: row.walletUserId || '',
    walletName: row.walletName || '',
    publisherUserId: row.publisherUserId || '',
    publisherOrgId: row.publisherOrgId || '',
    ownerDeptId: row.ownerDeptId || '',
    connectorDid: row.connectorDid || '',
    connectorId: row.connectorId || '',
    connectorName: row.connectorName || '',
    walletAddress: row.walletAddress || '',
    walletDid: row.walletDid || '',
    settlementRatioBps: Number(row.settlementRatioBps || 10000),
    status: row.status || 'ACTIVE',
  }
  dialogVisible.value = true
}

function formatRatio(value) {
  return `${(Number(value || 0) / 100).toFixed(2)}%`
}

onMounted(load)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Digital Wallet</span>
      <h2 class="page-title">把数字钱包主档和多个 Connector DID 关系维护成可分账绑定</h2>
      <p class="page-description">
        这里管理的是平台里的用户数字钱包。现在按“钱包主档 + Connector 绑定关系”建模，一个钱包 DID 可以同时绑定多个 Connector DID，一个 Connector DID 也可以绑定多个钱包 DID。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="dialogVisible = true">新增钱包</el-button>
        <el-button plain @click="load">刷新数据</el-button>
      </div>
    </section>

    <section class="panel-grid" v-loading="loading">
      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">钱包账户</h3>
              <p class="panel-subtitle">先看钱包主档，再看它下面挂了哪些 Connector DID 绑定、每条绑定的分账比例是多少，最后再核对累计余额和分账流水。</p>
            </div>
          </div>
          <div class="chip-list">
            <span class="chip">钱包主档数: {{ wallets.length }}</span>
            <span class="chip">绑定数: {{ totalBindings }}</span>
            <span class="chip">累计余额: {{ totalBalance }}</span>
            <span class="chip">累计分账量: {{ totalSettlement }}</span>
          </div>
          <div class="toolbar-actions">
            <el-input v-model="filters.walletUserId" placeholder="按钱包账号过滤，例如 user-provider-001" />
            <el-input v-model="filters.connectorDid" placeholder="按 Connector DID 过滤，例如 did:tds:warehouse-node" />
            <el-input v-model="filters.connectorId" placeholder="按 Connector 过滤，例如 connector-shanghai-provider" />
            <el-button type="primary" @click="load">查询</el-button>
          </div>
          <el-table :data="walletRows" stripe>
            <el-table-column prop="walletUserId" label="钱包账号" min-width="150" show-overflow-tooltip />
            <el-table-column prop="walletName" label="钱包名称" min-width="150" show-overflow-tooltip />
            <el-table-column prop="walletDid" label="钱包 DID" min-width="180" show-overflow-tooltip />
            <el-table-column label="发布 Connector" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">{{ row.connectorName || row.connectorId || '-' }}</template>
            </el-table-column>
            <el-table-column prop="connectorDid" label="Connector DID" min-width="180" show-overflow-tooltip />
            <el-table-column prop="walletAddress" label="链上地址" min-width="180" show-overflow-tooltip />
            <el-table-column prop="settlementRatioBps" label="分账比例" width="120">
              <template #default="{ row }">{{ formatRatio(row.settlementRatioBps) }}</template>
            </el-table-column>
            <el-table-column prop="balance" label="累计余额" width="120" />
            <el-table-column label="状态" width="120">
              <template #default="{ row }">{{ row.bindingStatus || row.status || '-' }}</template>
            </el-table-column>
            <el-table-column label="操作" width="90">
              <template #default="{ row }">
                <el-button type="primary" link @click="editWallet(row)">编辑</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!walletRows.length" description="还没有钱包绑定。先把钱包 DID 和 Connector DID 的关系配起来。" />
        </div>
      </article>

      <article class="panel-card" data-span="12">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">分账流水</h3>
              <p class="panel-subtitle">这部分是平台给用户的钱包分账记录。重点核对来源奖励、分账数量、状态和链上交易哈希是否一致。</p>
            </div>
          </div>
          <el-table :data="settlements" stripe>
            <el-table-column prop="settlementId" label="分账 ID" min-width="240" show-overflow-tooltip />
            <el-table-column prop="publisherUserId" label="发布账号" min-width="130" show-overflow-tooltip />
            <el-table-column prop="walletUserId" label="钱包账号" min-width="130" show-overflow-tooltip />
            <el-table-column label="Connector" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">{{ row.connectorName || row.connectorId || '-' }}</template>
            </el-table-column>
            <el-table-column prop="sourceRewardAmount" label="来源奖励" width="110" />
            <el-table-column prop="settlementAmount" label="分账数量" width="110" />
            <el-table-column prop="status" label="状态" width="130" />
            <el-table-column prop="txHash" label="链上交易" min-width="220" show-overflow-tooltip />
          </el-table>
          <el-empty v-if="!settlements.length" description="还没有分账流水。等真实传输完成并触发奖励后，这里会自动出现。" />
        </div>
      </article>
    </section>

    <el-dialog v-model="dialogVisible" title="配置数字钱包" width="760px">
      <el-form :model="form" label-width="130px">
        <el-form-item label="钱包账号">
          <el-input v-model="form.walletUserId" placeholder="user-provider-001" />
        </el-form-item>
        <el-form-item label="钱包名称">
          <el-input v-model="form.walletName" placeholder="风险中心钱包" />
        </el-form-item>
        <el-form-item label="发布账号">
          <el-input v-model="form.publisherUserId" placeholder="默认与钱包账号一致，可选补充" />
        </el-form-item>
        <el-form-item label="发布机构">
          <el-input v-model="form.publisherOrgId" placeholder="org-provider" />
        </el-form-item>
          <el-form-item label="归属部门">
          <el-input v-model="form.ownerDeptId" placeholder="dept-risk-center" />
        </el-form-item>
        <el-form-item label="Connector DID">
          <el-input v-model="form.connectorDid" placeholder="did:tds:warehouse-node" />
        </el-form-item>
        <el-form-item label="Connector 标识">
          <el-input v-model="form.connectorId" placeholder="connector-shanghai-provider" />
        </el-form-item>
        <el-form-item label="Connector 名称">
          <el-input v-model="form.connectorName" placeholder="上海生产 Connector" />
        </el-form-item>
        <el-form-item label="钱包地址">
          <el-input v-model="form.walletAddress" placeholder="0x..." />
        </el-form-item>
        <el-form-item label="钱包 DID">
          <el-input v-model="form.walletDid" placeholder="did:tds:user-wallet-001" />
        </el-form-item>
        <el-form-item label="分账比例(BPS)">
          <el-input-number v-model="form.settlementRatioBps" :min="0" :max="10000" :step="100" />
          <div class="form-tip">`10000 = 100%`，`7000 = 70%`。这个比例是“钱包 DID 与当前 Connector DID 关系”上的分账比例。</div>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="form.status">
            <el-option label="ACTIVE" value="ACTIVE" />
            <el-option label="DISABLED" value="DISABLED" />
          </el-select>
        </el-form-item>
      </el-form>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="saveWallet">保存钱包</el-button>
      </template>
    </el-dialog>
  </div>
</template>
