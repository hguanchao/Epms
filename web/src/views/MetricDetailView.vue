<template>
  <section class="metric-detail">
    <div class="head">
      <div class="eyebrow">ASSESSMENT / 考核数据明细</div>
      <h1 class="display title">按方案 <span class="ghost">动态成列</span></h1>
      <p class="desc">
        方案为必选项；动态列从该方案下员工已固化的关键数据集合反查，行数据按 data_id
        一次取回后在内存透视（设计 ADR）。分页上限 200，数据范围下推 SQL。
      </p>
    </div>

    <div class="filters">
      <el-select
        v-model="schemeId"
        class="scheme"
        size="large"
        placeholder="选择试用期方案"
        filterable
        @change="reload"
      >
        <el-option
          v-for="item in schemes"
          :key="item.id"
          :value="item.id"
          :label="item.schemeName"
        />
      </el-select>
      <el-radio-group v-model="query.tab" size="large" @change="reload">
        <el-radio-button :value="1">试用中</el-radio-button>
        <el-radio-button :value="2">已通过</el-radio-button>
        <el-radio-button :value="3">未通过</el-radio-button>
      </el-radio-group>
      <el-input
        v-model="query.keyword"
        class="kw"
        size="large"
        placeholder="姓名 / 工号"
        clearable
        @change="reload"
      />
      <el-input
        v-model="query.deptId"
        class="kw"
        size="large"
        placeholder="部门ID"
        clearable
        @change="reload"
      />
      <el-input
        v-model="query.deptCategory"
        class="kw"
        size="large"
        placeholder="部门类别"
        clearable
        @change="reload"
      />
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="预计转正起"
        end-placeholder="预计转正止"
        size="large"
        @change="onRangeChange"
      />
      <el-select
        v-model="query.flowStatuses"
        multiple
        collapse-tags
        size="large"
        placeholder="流程状态"
        class="multi"
        @change="reload"
      >
        <el-option v-for="(label, value) in FLOW_STATUS" :key="value" :value="value" :label="label" />
      </el-select>
      <el-select
        v-model="query.verifyStatuses"
        multiple
        collapse-tags
        size="large"
        placeholder="考核数据校验"
        class="multi"
        @change="reload"
      >
        <el-option v-for="(label, value) in VERIFY_STATUS" :key="value" :value="value" :label="label" />
      </el-select>
      <el-select
        v-model="query.aiResults"
        multiple
        collapse-tags
        size="large"
        placeholder="AI 评估结果"
        class="multi"
        @change="reload"
      >
        <el-option v-for="(label, value) in AI_RESULT" :key="value" :value="value" :label="label" />
      </el-select>
    </div>

    <el-table :data="page.rows" v-loading="loading" class="table" size="large">
      <el-table-column prop="empName" label="姓名" fixed="left" min-width="100" />
      <el-table-column prop="deptName" label="部门" min-width="130" />
      <el-table-column prop="expectedRegularDate" label="预计转正" width="115" />
      <el-table-column label="考核数据校验" width="115">
        <template #default="{ row }">
          <span :class="{ alert: row.verifyStatus === 3 }">{{ verifyText(row.verifyStatus) }}</span>
        </template>
      </el-table-column>
      <el-table-column
        v-for="col in page.columns"
        :key="col.metricCode"
        :label="col.unit ? `${col.metricName}（${col.unit}）` : col.metricName"
        min-width="120"
      >
        <template #default="{ row }">{{ row.values[col.metricCode] ?? '—' }}</template>
      </el-table-column>
      <template #empty>
        <el-empty description="请先选择试用期方案" />
      </template>
    </el-table>
    <el-pagination
      class="pager"
      layout="total, prev, pager, next, sizes"
      :total="page.total"
      :current-page="page.pageNo"
      :page-size="page.pageSize"
      :page-sizes="[30, 50, 100]"
      @current-change="(p: number) => { query.pageNo = p; reload() }"
      @size-change="(s: number) => { query.pageSize = s; reload() }"
    />
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { fetchEnabledSchemes } from '@/api/scheme'
import type { SchemeOption } from '@/api/scheme'
import { fetchMetricDetailPage } from '@/api/metric'
import type { MetricDetailPage } from '@/api/metric'

const FLOW_STATUS: Record<number, string> = {
  1: '待发起',
  2: '待提交',
  3: '审批中',
  4: '待生效',
  5: '已生效',
  6: '生效失败',
  7: '已终止',
  8: '已删除',
}
const VERIFY_STATUS: Record<number, string> = { 1: '待验证', 2: '正常', 3: '异常' }
const AI_RESULT: Record<number, string> = {
  1: '通过',
  2: '不通过',
  3: '不涉及',
  4: '未评估',
}

const schemes = ref<SchemeOption[]>([])
const schemeId = ref<number | null>(null)
const loading = ref(false)
const dateRange = ref<[string, string] | null>(null)
const query = reactive<{
  pageNo: number
  pageSize: number
  tab: number
  keyword: string
  deptId: string
  deptCategory: string
  flowStatuses: number[]
  verifyStatuses: number[]
  aiResults: number[]
}>({
  pageNo: 1,
  pageSize: 30,
  tab: 1,
  keyword: '',
  deptId: '',
  deptCategory: '',
  flowStatuses: [],
  verifyStatuses: [],
  aiResults: [],
})
const page = ref<MetricDetailPage>({ columns: [], rows: [], total: 0, pageNo: 1, pageSize: 30 })

async function reload() {
  if (!schemeId.value) {
    return
  }
  loading.value = true
  try {
    page.value = await fetchMetricDetailPage({
      schemeId: schemeId.value,
      ...query,
      expectedFrom: dateRange.value?.[0],
      expectedTo: dateRange.value?.[1],
    })
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

function onRangeChange() {
  reload()
}

function verifyText(status: number): string {
  return status === 1 ? '待验证' : status === 2 ? '正常' : '异常'
}

onMounted(async () => {
  try {
    schemes.value = await fetchEnabledSchemes()
  } catch {
    // 配置服务不可达时方案下拉为空
  }
})
</script>

<style scoped>
.head .title {
  font-size: clamp(40px, 5.4vw, 80px);
  margin: 22px 0 16px;
}

.desc {
  max-width: 680px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.9;
  font-weight: 300;
}

.filters {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  margin: 40px 0 22px;
}

.scheme {
  width: 280px;
}

.kw {
  width: 160px;
}

.multi {
  width: 170px;
}

.table {
  border: 1px solid var(--line);
}

.pager {
  margin-top: 18px;
  justify-content: flex-end;
}

.alert {
  color: var(--danger);
}
</style>
