import {
  CircleCheck,
  Connection,
  DataAnalysis,
  DocumentChecked,
  Files,
  OfficeBuilding,
  Tickets,
  UploadFilled,
  UserFilled,
} from '@element-plus/icons-vue'

export const routes = [
  {
    path: '/',
    redirect: '/dashboard',
  },
  {
    path: '/',
    component: () => import('../layout/AppShell.vue'),
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('../pages/DashboardPage.vue'),
        meta: { title: '总览驾驶舱', icon: DataAnalysis },
      },
      {
        path: 'identity-hub',
        name: 'IdentityHub',
        component: () => import('../pages/IdentityHubPage.vue'),
        meta: { title: '统一身份中心', icon: UserFilled },
      },
      {
        path: 'tenants',
        name: 'Tenants',
        component: () => import('../pages/TenantsPage.vue'),
        meta: { title: '租户与组织', icon: OfficeBuilding },
      },
      {
        path: 'partners',
        name: 'Partners',
        component: () => import('../pages/PartnersPage.vue'),
        meta: { title: '伙伴接入', icon: Connection },
      },
      {
        path: 'assets',
        name: 'Assets',
        component: () => import('../pages/AssetsPage.vue'),
        meta: { title: '资产目录', icon: Files },
      },
      {
        path: 'publish-center',
        name: 'PublishCenter',
        component: () => import('../pages/PublishCenterPage.vue'),
        meta: { title: '资产发布', icon: UploadFilled },
      },
      {
        path: 'access-requests',
        name: 'AccessRequests',
        component: () => import('../pages/AccessRequestsPage.vue'),
        meta: { title: '申请审批', icon: Tickets },
      },
      {
        path: 'functional-checks',
        name: 'FunctionalChecks',
        component: () => import('../pages/FunctionalChecksPage.vue'),
        meta: { title: '功能复查', icon: CircleCheck },
      },
      {
        path: 'audit-center',
        name: 'AuditCenter',
        component: () => import('../pages/AuditCenterPage.vue'),
        meta: { title: '审计中心', icon: DocumentChecked },
      },
    ],
  },
]
