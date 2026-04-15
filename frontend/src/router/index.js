import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    redirect: '/dashboard',
  },
  {
    path: '/dashboard',
    name: 'Dashboard',
    component: () => import('../views/Dashboard.vue'),
    meta: { title: '总览', icon: 'House' },
  },
  {
    path: '/assets',
    name: 'Assets',
    component: () => import('../views/Assets.vue'),
    meta: { title: '数据资产', icon: 'Files' },
  },
  {
    path: '/contracts',
    name: 'Contracts',
    component: () => import('../views/Contracts.vue'),
    meta: { title: '合约管理', icon: 'Document' },
  },
  {
    path: '/transfers',
    name: 'Transfers',
    component: () => import('../views/Transfers.vue'),
    meta: { title: '数据传输', icon: 'Connection' },
  },
  {
    path: '/exchange-trace',
    name: 'ExchangeTrace',
    component: () => import('../views/ExchangeTrace.vue'),
    meta: { title: '交换追踪', icon: 'Tickets' },
  },
  {
    path: '/tokens',
    name: 'Tokens',
    component: () => import('../views/Tokens.vue'),
    meta: { title: 'Token 激励', icon: 'Coin' },
  },
  {
    path: '/wallets',
    name: 'Wallets',
    component: () => import('../views/Wallets.vue'),
    meta: { title: '数字钱包', icon: 'WalletFilled' },
  },
  {
    path: '/identities',
    name: 'Identities',
    component: () => import('../views/Identities.vue'),
    meta: { title: '身份颁发', icon: 'Avatar' },
  },
  {
    path: '/nodes',
    name: 'Nodes',
    component: () => import('../views/Nodes.vue'),
    meta: { title: '节点目录', icon: 'Share' },
  },
  {
    path: '/warehouse-templates',
    name: 'WarehouseTemplates',
    component: () => import('../views/WarehouseTemplates.vue'),
    meta: { title: '查询模板', icon: 'SetUp' },
  },
  {
    path: '/trust',
    name: 'Trust',
    component: () => import('../views/Trust.vue'),
    meta: { title: '链上治理', icon: 'Connection' },
  },
  {
    path: '/api-center',
    name: 'ApiCenter',
    component: () => import('../views/ApiCenter.vue'),
    meta: { title: '接口总览', icon: 'Grid' },
  },
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

router.beforeEach((to) => {
  document.title = `${to.meta.title || 'TDS'} - 可信数据空间连接器`
})

export default router
export { routes }
