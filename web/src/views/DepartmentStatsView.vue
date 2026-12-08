<template>
  <section class="dept-stats">
    <div class="head">
      <div class="eyebrow">DEPARTMENTS / 部门情况</div>
      <h1 class="display title">从叶子 <span class="ghost">长到根</span></h1>
      <p class="desc">
        SQL 只聚合叶子部门，应用层按物化路径回溯累加，父级天然包含子部门数据；
        一致率分母为 0 显示短横线，默认日期筛选取预计转正日前后各 3 个月（QD-20 待确认）。
      </p>
    </div>

    <div class="filters">
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="预计转正起"
        end-placeholder="预计转正止"
        size="large"
        @change="onRangeChange"
      />
      <el-input
        v-model="query.deptCategory"
        class="kw"
        size="large"
        placeholder="部门类别"
        clearable
        @change="reload"
      />
    </div>

    <el-table :data="rows" v-loading="loading" class="table" size="large">
      <el-table-column label="部门" min-width="200">
        <template #default="{ row }">
          <span class="dept" :style="{ paddingLeft: ((row.deptLevel || 1) - 1) * 22 + 'px' }">
            {{ row.deptName }}
          </span>
        </template>
      </el-table-column>
      <el-table-column label="试用期员工数" min-width="220">
        <template #default="{ row }">
          <div class="bar-cell">
            <div class="bar-track">
              <div class="bar-fill" :style="{ width: pct(row.total) }"></div>
            </div>
            <el-link
              type="primary"
              class="bar-val drill"
              :underline="false"
              @click="drill(row)"
            >
              {{ row.total }}
            </el-link>
          </div>
        </template>
      </el-table-column>
      <el-table-column prop="passed" label="通过" width="80" />
      <el-table-column prop="failed" label="不通过" width="90" />
      <el-table-column prop="aiPassed" label="AI通过" width="90" />
      <el-table-column prop="aiFailed" label="AI不通过" width="100" />
      <el-table-column prop="aiConsistencyRate" label="一致率" width="90" />
      <el-table-column prop="dueSoon" label="即将到期" width="95" />
      <el-table-column prop="overdueNotLaunched" label="到期未发起" width="105" />
      <el-table-column prop="overdueNotRegular" label="到期未转正" width="105" />
      <el-table-column label="方案异常" width="95">
        <template #default="{ row }">
          <span :class="{ alert: row.schemeError > 0 }">{{ row.schemeError }}</span>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="暂无统计数据" />
      </template>
    </el-table>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { fetchDepartmentStats } from '@/api/department'
import type { DepartmentStatsVO } from '@/api/department'

const router = useRouter()
const rows = ref<DepartmentStatsVO[]>([])
const loading = ref(false)
const query = reactive<{ expectedFrom: string; expectedTo: string; deptCategory: string }>({
  expectedFrom: defaultFrom(),
  expectedTo: defaultTo(),
  deptCategory: '',
})

function defaultFrom(): string {
  const d = new Date()
  d.setMonth(d.getMonth() - 3)
  return d.toISOString().slice(0, 10)
}

function defaultTo(): string {
  const d = new Date()
  d.setMonth(d.getMonth() + 3)
  return d.toISOString().slice(0, 10)
}

const dateRange = ref<[string, string] | null>([query.expectedFrom, query.expectedTo])

function onRangeChange() {
  if (dateRange.value) {
    query.expectedFrom = dateRange.value[0]
    query.expectedTo = dateRange.value[1]
  } else {
    query.expectedFrom = ''
    query.expectedTo = ''
  }
  reload()
}

const maxTotal = computed(() => Math.max(1, ...rows.value.map((row) => row.total)))

function pct(total: number): string {
  return Math.round((total / maxTotal.value) * 100) + '%'
}

/**
 * 数值钻取：跳驾驶舱并带入相同筛选（目标页面 QD-20 待确认，先跳试用期员工 tab）
 */
function drill(row: DepartmentStatsVO) {
  if (row.total === 0) {
    ElMessage.info('该部门暂无数据可钻取')
    return
  }
  router.push({
    path: '/',
    query: {
      tab: '1',
      deptId: row.deptId,
      expectedFrom: query.expectedFrom,
      expectedTo: query.expectedTo,
    },
  })
}

async function reload() {
  loading.value = true
  try {
    rows.value = await fetchDepartmentStats({
      expectedFrom: query.expectedFrom || undefined,
      expectedTo: query.expectedTo || undefined,
      deptCategory: query.deptCategory || undefined,
    })
  } catch {
    // 错误已由拦截器统一弹出，页面降级为空态
  } finally {
    loading.value = false
  }
}

onMounted(reload)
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
  margin-top: 36px;
}

.kw {
  width: 180px;
}

.table {
  margin-top: 28px;
  border: 1px solid var(--line);
}

.drill {
  font-family: var(--font-display);
  font-weight: 700;
}

.dept {
  font-weight: 500;
}

.bar-cell {
  display: flex;
  align-items: center;
  gap: 12px;
}

.bar-track {
  display: inline-block;
  vertical-align: middle;
  width: 140px;
  height: 10px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.06);
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 999px;
  background: linear-gradient(90deg, rgba(216, 255, 62, 0.35), var(--acid));
  transition: width 0.8s cubic-bezier(0.16, 1, 0.3, 1);
}

.bar-val {
  margin-left: 10px;
  font-family: var(--font-display);
  font-weight: 700;
  color: var(--acid);
}

.alert {
  color: var(--danger);
}
</style>
