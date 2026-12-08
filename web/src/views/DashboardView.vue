<template>
  <section class="dashboard">
    <div class="head">
      <div class="eyebrow">METRICS / 指标卡</div>
      <h1 class="display title">试用中 <span class="ghost">在说话</span></h1>
      <p class="desc">
        六个指标卡来自一条聚合 SQL，与当前页筛选解耦；即将到期含 0 与 30 两端，
        到期未发起取流程状态 {待发起, 待提交, 发起失败, 已删除} 四类（设计 5.5.1）。
      </p>
    </div>

    <div class="metrics">
      <div
        v-for="item in metricCards"
        :key="item.label"
        class="metric-card"
        :class="{ alert: item.alert }"
      >
        <div class="label-row">
          <span class="label">{{ item.label }}</span>
          <component :is="item.icon" :size="18" class="icon" />
        </div>
        <div class="num">{{ item.value ?? '—' }}<span class="unit">人</span></div>
        <div class="foot">{{ item.foot }}</div>
      </div>
    </div>

    <div class="list-head">
      <div class="eyebrow">EMPLOYEES / 试用期员工</div>
      <div class="filters">
        <el-radio-group v-model="query.tab" size="small" @change="reload">
          <el-radio-button :value="1">试用中</el-radio-button>
          <el-radio-button :value="2">已通过</el-radio-button>
          <el-radio-button :value="3">未通过</el-radio-button>
          <el-radio-button :value="0">全部</el-radio-button>
        </el-radio-group>
        <el-input
          v-model="query.keyword"
          size="small"
          placeholder="姓名 / 工号"
          clearable
          class="kw"
          @change="reload"
        />
      </div>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="empName" label="姓名" min-width="100" />
      <el-table-column prop="deptName" label="部门" min-width="140" />
      <el-table-column prop="positionName" label="岗位" min-width="130" />
      <el-table-column prop="schemeName" label="方案" min-width="160" />
      <el-table-column prop="expectedRegularDate" label="预计转正" width="120" />
      <el-table-column prop="flowStatusName" label="流程状态" width="110" />
      <el-table-column label="最终得分" width="100">
        <template #default="{ row }">{{ row.finalScore ?? '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="130" fixed="right">
        <template #default="{ row }">
          <el-button link type="primary" @click="openDetail(row.dataId)">详情</el-button>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无数据（未登录或后端未启动时接口会降级为空态）" />
      </template>
    </el-table>
    <el-pagination
      class="pager"
      layout="total, prev, pager, next, sizes"
      :total="page.total"
      :current-page="page.current"
      :page-size="page.size"
      :page-sizes="[30, 50, 100]"
      @current-change="(p: number) => { query.pageNo = p; reload() }"
      @size-change="(s: number) => { query.pageSize = s; reload() }"
    />
    <EmployeeDetailDrawer :data-id="detailDataId" @refreshed="reload" />
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import {
  Users,
  Timer,
  FileClock,
  CalendarX,
  Bot,
  GitBranch,
} from 'lucide-vue-next'
import { useRoute } from 'vue-router'
import { fetchEmployees, fetchSummary } from '@/api/probation'
import type { EmployeeListVO, EmployeeQuery, PageResult, ProbationSummary } from '@/api/probation'
import EmployeeDetailDrawer from './EmployeeDetailDrawer.vue'

const summary = ref<ProbationSummary | null>(null)
const page = ref<PageResult<EmployeeListVO>>({ records: [], total: 0, current: 1, size: 30 })
const query = reactive<EmployeeQuery>({ tab: 1, pageNo: 1, pageSize: 30, keyword: '' })
const loading = ref(false)
const detailDataId = ref<string | null>(null)

function openDetail(dataId: string) {
  detailDataId.value = dataId
}

const metricCards = computed(() => [
  { label: '待转正', icon: Users, value: summary.value?.pendingRegular, foot: '试用中全量', alert: false },
  { label: '即将到期', icon: Timer, value: summary.value?.expiringSoon, foot: '0 ~ 30 天窗口', alert: false },
  { label: '到期未发起', icon: FileClock, value: summary.value?.overdueNotLaunched, foot: '含待提交 / 已删除', alert: true },
  { label: '到期未转正', icon: CalendarX, value: summary.value?.overdueNotRegular, foot: '不看流程状态', alert: false },
  { label: 'AI 评估未通过', icon: Bot, value: summary.value?.aiFailed, foot: '兜底不影响口径', alert: true },
  { label: '方案异常', icon: GitBranch, value: summary.value?.schemeError, foot: '待人工指定方案', alert: true },
])

async function reload() {
  loading.value = true
  try {
    page.value = await fetchEmployees({ ...query })
  } catch {
    // 错误提示已由拦截器统一弹出，页面降级为空态
  } finally {
    loading.value = false
  }
}

async function loadSummary() {
  try {
    summary.value = await fetchSummary()
  } catch {
    // 同上：空态兜底
  }
}

onMounted(() => {
  // 部门统计钻取等入口会通过 query 带入筛选（QD-20 前置口径）
  const q = useRoute().query
  if (q.tab) {
    query.tab = Number(q.tab)
  }
  if (q.deptId) {
    query.deptId = String(q.deptId)
  }
  if (q.expectedFrom) {
    query.expectedFrom = String(q.expectedFrom)
  }
  if (q.expectedTo) {
    query.expectedTo = String(q.expectedTo)
  }
  loadSummary()
  reload()
})
</script>

<style scoped>
.dashboard {
  position: relative;
  z-index: 1;
}

.head .title {
  font-size: clamp(44px, 6vw, 88px);
  margin: 22px 0 16px;
}

.desc {
  max-width: 640px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.9;
  font-weight: 300;
}

.metrics {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(220px, 1fr));
  gap: 14px;
  margin: 48px 0 64px;
}

.metric-card .label-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.metric-card .icon {
  color: var(--acid);
  opacity: 0.85;
}

.metric-card.alert .icon {
  color: var(--danger);
}

.list-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  flex-wrap: wrap;
  gap: 18px;
  margin-bottom: 22px;
}

.filters {
  display: flex;
  gap: 12px;
  align-items: center;
}

.kw {
  width: 200px;
}

.table {
  border: 1px solid var(--line);
}

.pager {
  margin-top: 18px;
  justify-content: flex-end;
}
</style>
