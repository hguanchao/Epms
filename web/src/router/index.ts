import { createRouter, createWebHistory } from 'vue-router'
import { useSessionStore } from '@/stores/session'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    { path: '/login', name: 'login', component: () => import('@/views/LoginView.vue') },
    {
      path: '/app',
      component: () => import('@/layouts/AppShellView.vue'),
      children: [
        { path: '', name: 'appHome', component: () => import('@/views/AppHomeView.vue') },
        {
          path: 'assessment/:dataId',
          name: 'appAssessment',
          component: () => import('@/views/AppAssessmentView.vue'),
        },
      ],
    },
    {
      path: '/',
      component: () => import('@/layouts/BasicLayout.vue'),
      children: [
        { path: '', name: 'dashboard', component: () => import('@/views/DashboardView.vue') },
        {
          path: 'exports',
          name: 'exports',
          component: () => import('@/views/ExportCenterView.vue'),
        },
        {
          path: 'departments',
          name: 'departments',
          component: () => import('@/views/DepartmentStatsView.vue'),
        },
        {
          path: 'metric-details',
          name: 'metricDetails',
          component: () => import('@/views/MetricDetailView.vue'),
        },
        {
          path: 'batch-ops',
          name: 'batchOps',
          component: () => import('@/views/BatchOpsView.vue'),
        },
        {
          path: 'notifications',
          name: 'notifications',
          component: () => import('@/views/NotifyLogView.vue'),
        },
        {
          path: 'config',
          component: () => import('@/layouts/ConfigLayout.vue'),
          redirect: '/config/metrics',
          children: [
            {
              path: 'metric-categories',
              name: 'cfgMetricCategories',
              component: () => import('@/views/config/CategoryView.vue'),
              props: { kind: 'metric' },
            },
            {
              path: 'template-categories',
              name: 'cfgTemplateCategories',
              component: () => import('@/views/config/CategoryView.vue'),
              props: { kind: 'template' },
            },
            { path: 'metrics', name: 'cfgMetrics', component: () => import('@/views/config/MetricView.vue') },
            { path: 'templates', name: 'cfgTemplates', component: () => import('@/views/config/TemplateView.vue') },
            { path: 'schemes', name: 'cfgSchemes', component: () => import('@/views/config/SchemeView.vue') },
          ],
        },
        {
          path: 'system',
          component: () => import('@/layouts/SystemLayout.vue'),
          redirect: '/system/roles',
          children: [
            { path: 'roles', name: 'sysRoles', component: () => import('@/views/system/RoleView.vue') },
            { path: 'users', name: 'sysUsers', component: () => import('@/views/system/UserView.vue') },
            { path: 'menus', name: 'sysMenus', component: () => import('@/views/system/MenuView.vue') },
            { path: 'depts', name: 'sysDepts', component: () => import('@/views/system/DeptView.vue') },
            { path: 'posts', name: 'sysPosts', component: () => import('@/views/system/PostView.vue') },
            { path: 'dicts', name: 'sysDicts', component: () => import('@/views/system/DictView.vue') },
            { path: 'tenants', name: 'sysTenants', component: () => import('@/views/system/TenantView.vue') },
            { path: 'regions', name: 'sysRegions', component: () => import('@/views/system/RegionView.vue') },
            { path: 'configs', name: 'sysConfigs', component: () => import('@/views/system/ConfigView.vue') },
          ],
        },
      ],
    },
  ],
})

router.beforeEach((to) => {
  const session = useSessionStore()
  session.restore()
  if (to.name !== 'login' && !session.authenticated) {
    // 员工端/管理端共用登录页；带 redirect 让登录后回到被拦截的页面
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  if (to.name === 'login' && session.authenticated) {
    return { path: String(to.query.redirect || '/app') }
  }
})

export default router
