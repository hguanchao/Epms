<template>
  <section class="export-center">
    <div class="head">
      <div class="eyebrow">EXPORTS / 任务中心</div>
      <h1 class="display title">异步 <span class="ghost">导出</span></h1>
      <p class="desc">
        单用户并发上限 2（超限 60001），文件 7 天过期（60002），requestId 24 小时内幂等。
        创建后任务在后台生成，页面每 2 秒轮询一次进度。
      </p>
    </div>

    <div class="actions">
      <el-select v-model="type" class="type" size="large">
        <el-option label="试用期员工列表" value="EMPLOYEE_LIST" />
        <el-option label="部门情况统计" value="DEPARTMENT_STATS" />
        <el-option label="考核数据明细" value="ASSESSMENT_DETAIL" />
      </el-select>
      <el-button v-auth="'probation:export'" type="primary" size="large" :loading="creating" @click="create">
        创建导出任务
      </el-button>
    </div>

    <el-table :data="rows" class="table" size="large">
      <el-table-column prop="taskNo" label="任务编号" min-width="200" />
      <el-table-column label="类型" min-width="140">
        <template #default="{ row }">{{ typeName(row.exportType) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusTag(row)" effect="plain">{{ statusText(row.status) }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="文件" min-width="180">
        <template #default="{ row }">{{ taskState[row.taskNo]?.fileName || '—' }}</template>
      </el-table-column>
      <el-table-column label="完成时间" width="170">
        <template #default="{ row }">{{ taskState[row.taskNo]?.finishTime || '—' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="110">
        <template #default="{ row }">
          <el-button
            v-if="taskState[row.taskNo]?.status === 2"
            link
            type="primary"
            @click="download(row.taskNo)"
          >
            下载
          </el-button>
          <span v-else-if="taskState[row.taskNo]?.status === 3" class="fail">
            {{ taskState[row.taskNo]?.failReason || '失败' }}
          </span>
        </template>
      </el-table-column>
      <template #empty>
        <el-empty description="还没有导出任务" />
      </template>
    </el-table>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import {
  createExport,
  exportDownloadUrl,
  fetchExportTask,
  type ExportTaskVO,
  type ExportType,
} from '@/api/export'

interface RecentTask {
  taskNo: string
  exportType: ExportType
}

const STORAGE_KEY = 'epms.export.recent'
const TYPE_NAMES: Record<string, string> = {
  EMPLOYEE_LIST: '员工列表',
  DEPARTMENT_STATS: '部门统计',
  ASSESSMENT_DETAIL: '考核明细',
}

const type = ref<ExportType>('EMPLOYEE_LIST')
const creating = ref(false)
const recent = ref<RecentTask[]>([])
const taskState = reactive<Record<string, ExportTaskVO>>({})
let timer: number | undefined

const rows = computed(() =>
  recent.value.map((item) => ({ ...item, status: taskState[item.taskNo]?.status ?? 1 })),
)

async function create() {
  creating.value = true
  try {
    const taskNo = await createExport(type.value, {})
    recent.value = [{ taskNo, exportType: type.value }, ...recent.value.filter((t) => t.taskNo !== taskNo)]
    localStorage.setItem(STORAGE_KEY, JSON.stringify(recent.value))
    ElMessage.success('任务已创建，正在后台生成文件')
    await refresh(taskNo)
    schedule()
  } catch {
    // 拦截器已弹错（并发超限 60001 等）
  } finally {
    creating.value = false
  }
}

async function refresh(taskNo: string) {
  try {
    taskState[taskNo] = await fetchExportTask(taskNo)
  } catch {
    // 单个任务查询失败不打断其他任务
  }
}

function poll() {
  const running = recent.value.filter((item) => taskState[item.taskNo]?.status === 1)
  running.forEach((item) => refresh(item.taskNo))
}

function schedule() {
  if (timer !== undefined) {
    return
  }
  timer = window.setInterval(() => {
    poll()
    const stillRunning = recent.value.some((item) => taskState[item.taskNo]?.status === 1)
    if (!stillRunning) {
      window.clearInterval(timer)
      timer = undefined
    }
  }, 2000)
}

function download(taskNo: string) {
  window.open(exportDownloadUrl(taskNo))
}

function typeName(code: string): string {
  return TYPE_NAMES[code] || code
}

function statusText(status: number | undefined): string {
  return status === 2 ? '成功' : status === 3 ? '失败' : '处理中'
}

function statusTag(row: RecentTask & { status: number }) {
  return row.status === 2 ? 'success' : row.status === 3 ? 'danger' : 'warning'
}

onMounted(() => {
  try {
    recent.value = JSON.parse(localStorage.getItem(STORAGE_KEY) || '[]')
  } catch {
    recent.value = []
  }
  recent.value.forEach((item) => refresh(item.taskNo))
  schedule()
})

onUnmounted(() => {
  if (timer !== undefined) {
    window.clearInterval(timer)
  }
})
</script>

<style scoped>
.head .title {
  font-size: clamp(40px, 5.4vw, 80px);
  margin: 22px 0 16px;
}

.desc {
  max-width: 660px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.9;
  font-weight: 300;
}

.actions {
  display: flex;
  gap: 14px;
  margin: 42px 0 24px;
}

.type {
  width: 240px;
}

.table {
  border: 1px solid var(--line);
}

.fail {
  color: var(--danger);
  font-size: 12px;
}
</style>
