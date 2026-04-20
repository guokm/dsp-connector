<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  buildWarehouseAssetPayload,
  createAsset,
  deleteAsset,
  extractError,
  listAssetsPage,
} from '../api/edc'

const loading = ref(false)
const assets = ref([])
const dialogVisible = ref(false)
const form = ref(defaultForm())
const currentPage = ref(1)
const pageSize = 10
const hasNextPage = ref(false)
const pageCount = computed(() => (hasNextPage.value ? currentPage.value + 1 : Math.max(1, currentPage.value)))

function defaultForm() {
  return {
    id: '',
    name: '',
    description: '',
    queryTemplateId: '',
    queryParams: '',
    nodeDid: 'did:tds:warehouse-node',
    connectorId: '',
    connectorName: '',
    publisherUserId: '',
    publisherOrgId: '',
    ownerDeptId: '',
    rewardNodeAddress: '',
    rewardNodeDid: '',
    fileName: '',
    mediaType: 'text/csv',
  }
}

const payloadPreview = computed(() => {
  return buildWarehouseAssetPayload({
    id: form.value.id || 'asset-demo',
    name: form.value.name || '业务数据资产',
    description: form.value.description,
    queryTemplateId: form.value.queryTemplateId || 'mockCustomerRisk',
    queryParams: form.value.queryParams,
    nodeDid: form.value.nodeDid,
    connectorId: form.value.connectorId,
    connectorName: form.value.connectorName,
    publisherUserId: form.value.publisherUserId,
    publisherOrgId: form.value.publisherOrgId,
    ownerDeptId: form.value.ownerDeptId,
    rewardNodeAddress: form.value.rewardNodeAddress,
    rewardNodeDid: form.value.rewardNodeDid,
    fileName: form.value.fileName,
    mediaType: form.value.mediaType,
  })
})

function getAddress(row) {
  return row.dataAddress || row['edc:dataAddress'] || {}
}

function getProperties(row) {
  return row.properties || row['edc:properties'] || {}
}

function getTemplateId(row) {
  const address = getAddress(row)
  return address.queryTemplateId || address.queryTemplate || address['edc:queryTemplateId'] || address['edc:queryTemplate'] || '-'
}

function getRewardNode(row) {
  const address = getAddress(row)
  return address.rewardNodeDid || address.rewardNodeAddress || '-'
}

function getConnector(row) {
  const properties = getProperties(row)
  const address = getAddress(row)
  return properties.connectorName || address.connectorName || properties.connectorId || address.connectorId || '-'
}

function getPublisher(row) {
  const properties = getProperties(row)
  const address = getAddress(row)
  return properties.publisherUserId || address.publisherUserId || '-'
}

function getOwnership(row) {
  const properties = getProperties(row)
  const address = getAddress(row)
  const org = properties.publisherOrgId || address.publisherOrgId || '-'
  const dept = properties.ownerDeptId || address.ownerDeptId || '-'
  return `${org} / ${dept}`
}

async function load(page = currentPage.value) {
  loading.value = true
  try {
    const result = await listAssetsPage((page - 1) * pageSize, pageSize)
    assets.value = result.items || []
    currentPage.value = page
    hasNextPage.value = !!result.hasNext
  } catch (error) {
    ElMessage.error(`加载资产失败: ${extractError(error)}`)
  } finally {
    loading.value = false
  }
}

function handlePageChange(page) {
  load(page)
}

async function handleCreate() {
  if (!form.value.id || !form.value.queryTemplateId) {
    ElMessage.warning('资产 ID 和查询模板 ID 必填。')
    return
  }

  try {
    await createAsset(payloadPreview.value)
    ElMessage.success('资产已注册，可继续绑定策略与合同定义。')
    dialogVisible.value = false
    form.value = defaultForm()
    await load()
  } catch (error) {
    ElMessage.error(`创建资产失败: ${extractError(error)}`)
  }
}

async function handleDelete(assetId) {
  try {
    await ElMessageBox.confirm(`确认删除资产 ${assetId} 吗？`, '删除资产', { type: 'warning' })
    await deleteAsset(assetId)
    ElMessage.success('资产已删除。')
    await load()
  } catch (error) {
    if (error !== 'cancel') {
      ElMessage.error(`删除失败: ${extractError(error)}`)
    }
  }
}

onMounted(load)
</script>

<template>
  <div class="view-shell">
    <section class="page-banner">
      <span class="page-kicker">Asset Registry</span>
      <h2 class="page-title">把数仓查询模板登记成可治理资产，而不是直接裸露库表</h2>
      <p class="page-description">
        资产页负责把真实数仓能力映射成 `GroupWarehouse` 数据资产。业务方看到的是可共享的数据产品，数仓团队维护的是模板、参数白名单和输出格式，两边职责在这里分开。
      </p>
      <div class="page-actions">
        <el-button type="primary" @click="dialogVisible = true">注册资产</el-button>
        <el-button plain @click="load">刷新资产列表</el-button>
      </div>
    </section>

    <section class="panel-grid">
      <article class="panel-card" data-span="8">
        <div class="panel-inner">
          <div class="panel-heading">
            <div>
              <h3 class="panel-title">资产清单</h3>
              <p class="panel-subtitle">重点看 `queryTemplateId`、发布归属、奖励节点信息和资产说明是否一致，这些会直接影响后续合同绑定、审计归责与 Token 结算。</p>
            </div>
          </div>

          <el-table :data="assets" v-loading="loading" stripe>
            <el-table-column prop="@id" label="资产 ID" min-width="220" show-overflow-tooltip />
            <el-table-column label="名称" min-width="160" show-overflow-tooltip>
              <template #default="{ row }">
                {{ getProperties(row).name || row['@id'] }}
              </template>
            </el-table-column>
            <el-table-column label="发布 Connector" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ getConnector(row) }}</template>
            </el-table-column>
            <el-table-column label="查询模板" min-width="170" show-overflow-tooltip>
              <template #default="{ row }">{{ getTemplateId(row) }}</template>
            </el-table-column>
            <el-table-column label="发布人" min-width="140" show-overflow-tooltip>
              <template #default="{ row }">{{ getPublisher(row) }}</template>
            </el-table-column>
            <el-table-column label="归属组织/部门" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">{{ getOwnership(row) }}</template>
            </el-table-column>
            <el-table-column label="奖励节点" min-width="180" show-overflow-tooltip>
              <template #default="{ row }">{{ getRewardNode(row) }}</template>
            </el-table-column>
            <el-table-column label="类型" width="140">
              <template #default="{ row }">
                <el-tag>{{ getAddress(row).type || '-' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button type="danger" link @click="handleDelete(row['@id'])">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!loading && !assets.length" description="还没有资产。先创建查询模板，再在这里登记。" />
          <div class="table-pagination">
            <el-pagination
              :current-page="currentPage"
              :page-size="pageSize"
              layout="prev, pager, next"
              :page-count="pageCount"
              @current-change="handlePageChange"
            />
          </div>
        </div>
      </article>

      <article class="panel-card" data-span="4">
        <div class="panel-inner">
                  <div class="panel-heading">
                    <div>
                      <h3 class="panel-title">数仓配合清单</h3>
                      <p class="panel-subtitle">先让数仓团队把下面几项准备好，再来注册资产，后面谈判和传输会顺很多。这里的关键不是“写 SQL”，而是约定模板和执行方式。</p>
                    </div>
                  </div>
                  <div class="help-list">
                    <div class="help-item">
                      <div class="help-title">查询模板 ID</div>
                      <div class="help-text">例如 `mockCustomerRisk`。它不是 SQL 本身，而是白名单模板编号。现在优先从 MySQL 的 `warehouse_query_template` 表维护，找不到时才回退到 `warehouse-queries.properties`。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">参数约定</div>
                      <div class="help-text">约定 `queryParams` 的顺序与含义，比如 `2026-04-07|ALL`。系统会把它拆成 `${0}=2026-04-07`、`${1}=ALL` 去套模板。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">输出格式</div>
                      <div class="help-text">确定 `mediaType` 和文件名规范，建议统一 CSV/JSON，便于接收方直接落地。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">GroupWarehouse 类型</div>
                      <div class="help-text">表示这是“数仓查询型资产”。传输时不会直接读本地文件，而是先按模板去执行 JDBC/HTTP 查询，再把结果流式推给消费方。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">平台账号归属</div>
                      <div class="help-text">发布时要把 `publisherUserId`、`publisherOrgId`、`ownerDeptId` 一起登记。链上仍记录节点 DID，但平台需要靠这三项做责任归属、钱包绑定和二次分账。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">发布 Connector</div>
                      <div class="help-text">`connectorId` 用来表达这份资产最终挂到哪个 Connector。后续数字钱包和分账流水会优先按 Connector DID 命中绑定关系，并兼容 `connectorId` 做平台路由与核账。</div>
                    </div>
                    <div class="help-item">
                      <div class="help-title">奖励节点归属</div>
                      <div class="help-text">如果需要 TDST 激励，提前确认提供方节点 DID 和链上地址，避免后续台账挂空。</div>
            </div>
          </div>
        </div>
      </article>
    </section>

    <el-dialog v-model="dialogVisible" title="注册 GroupWarehouse 资产" width="880px">
      <div class="panel-grid">
        <article class="panel-card" data-span="7">
          <div class="panel-inner">
            <el-form :model="form" label-width="120px">
              <el-form-item label="资产 ID">
                <el-input v-model="form.id" placeholder="asset-customer-risk-daily" />
              </el-form-item>
              <el-form-item label="资产名称">
                <el-input v-model="form.name" placeholder="客户风险日报" />
              </el-form-item>
              <el-form-item label="资产说明">
                <el-input v-model="form.description" type="textarea" :rows="3" placeholder="写清楚字段范围、口径、更新频率和使用边界。" />
              </el-form-item>
              <el-form-item>
                <template #label>
                  <span class="field-label">
                    查询模板 ID
                    <el-tooltip content="模板编号，不是 SQL。本项目会先根据这个 ID 去白名单模板中找到实际 JDBC/HTTP 查询配置。" placement="top">
                      <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                    </el-tooltip>
                  </span>
                </template>
                <el-input v-model="form.queryTemplateId" placeholder="mockCustomerRisk / customerRiskDaily" />
                <div class="form-tip">优先对应 MySQL `warehouse_query_template` 表里的模板；数据库里没有时才回退到 `conf/warehouse-queries.properties`。比如 `mockCustomerRisk` 实际会映射到 mock 数仓接口 `/query/customer_risk?bizDate=${0}&region=${1}`。</div>
                <div class="form-tip">推荐先去“查询模板”页维护模板，再回到这里注册资产；这样模板改动不会和资产定义耦在一起。</div>
              </el-form-item>
              <el-form-item>
                <template #label>
                  <span class="field-label">
                    查询参数
                    <el-tooltip content="按模板约定顺序传参，支持使用 | 分隔。系统会把第一个参数替换到 ${0}，第二个参数替换到 ${1}。" placement="top">
                      <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                    </el-tooltip>
                  </span>
                </template>
                <el-input v-model="form.queryParams" placeholder="2026-04-07|ALL" />
                <div class="form-tip">传参顺序要和模板中的占位符一致。比如 `2026-04-07|ALL` 会依次替换模板里的 `${0}` 和 `${1}`。</div>
              </el-form-item>
              <el-form-item>
                <template #label>
                  <span class="field-label">
                    节点 DID
                    <el-tooltip content="资产归属节点的身份标识，主要用于治理查询、审计归属和链上 DID 关联，不是数据库地址。" placement="top">
                      <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                    </el-tooltip>
                  </span>
                </template>
                <el-input v-model="form.nodeDid" placeholder="did:tds:warehouse-node" />
                <div class="form-tip">这是资产归属节点的身份标识，主要用于治理查询、审计和链上 DID 关联，不是数据库地址。</div>
              </el-form-item>
              <el-form-item label="发布 Connector">
                <el-input v-model="form.connectorId" placeholder="connector-shanghai-provider" />
                <div class="form-tip">用业务能识别的 connector 标识表达“这份资产发布到哪个 Connector”。后续用户钱包和分账流水会以它为主键之一。</div>
              </el-form-item>
              <el-form-item label="Connector 名称">
                <el-input v-model="form.connectorName" placeholder="上海生产 Connector" />
              </el-form-item>
              <el-form-item label="发布账号">
                <el-input v-model="form.publisherUserId" placeholder="user-provider-001" />
                <div class="form-tip">平台内真正发布该资产的业务账号。它不直接上链，但会进入本地审计和业务台账。</div>
              </el-form-item>
              <el-form-item label="发布机构">
                <el-input v-model="form.publisherOrgId" placeholder="org-provider" />
              </el-form-item>
              <el-form-item label="归属部门">
                <el-input v-model="form.ownerDeptId" placeholder="dept-risk-center" />
                <div class="form-tip">建议按实际收益归属部门维护，后续分账、统计和报表都用这个字段聚合。</div>
              </el-form-item>
              <el-form-item>
                <template #label>
                  <span class="field-label">
                    奖励地址
                    <el-tooltip content="如果启用 Token，奖励会发给这个链上地址。无链模式或不发奖时可以先留空。" placement="top">
                      <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                    </el-tooltip>
                  </span>
                </template>
                <el-input v-model="form.rewardNodeAddress" placeholder="0x..." />
              </el-form-item>
              <el-form-item>
                <template #label>
                  <span class="field-label">
                    奖励 DID
                    <el-tooltip content="如果启用 Token，用来标记奖励归属的 DID。未填时，后续可回退到节点 DID。" placement="top">
                      <el-icon class="field-help-trigger"><QuestionFilled /></el-icon>
                    </el-tooltip>
                  </span>
                </template>
                <el-input v-model="form.rewardNodeDid" placeholder="did:tds:provider-node" />
              </el-form-item>
              <el-form-item label="文件名">
                <el-input v-model="form.fileName" placeholder="customer-risk-20260407.csv" />
              </el-form-item>
              <el-form-item label="媒体类型">
                <el-input v-model="form.mediaType" placeholder="text/csv" />
              </el-form-item>
            </el-form>
          </div>
        </article>

        <article class="panel-card" data-span="5">
          <div class="panel-inner">
            <div class="panel-heading">
              <div>
                <h3 class="panel-title">请求体预览</h3>
                <p class="panel-subtitle">前端最终会按这个 JSON 调用 `/api/management/v3/assets`。</p>
              </div>
            </div>
            <pre class="data-pre">{{ JSON.stringify(payloadPreview, null, 2) }}</pre>
          </div>
        </article>
      </div>

      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" @click="handleCreate">确认注册</el-button>
      </template>
    </el-dialog>
  </div>
</template>
