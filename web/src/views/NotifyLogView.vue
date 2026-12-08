<template>
  <section class="notify-page">
    <div class="head">
      <div class="eyebrow">NOTIFY / 通知记录</div>
      <h1 class="display title">投递 <span class="ghost">追踪</span></h1>
      <p class="desc">
        催办、预警、祝贺信与 HRBP 告警共用一套投递链路。失败记录由补偿任务自动重投，
        死信需人工介入：修复邮箱等数据后点击「重投」即可。
      </p>
    </div>

    <div class="filters">
      <el-select v-model="query.notifyType" size="large" placeholder="通知类型" clearable class="sel" @change="reload">
        <el-option :value="1" label="催办" />
        <el-option :value="2" label="预警 / 告警" />
        <el-option :value="3" label="祝贺信" />
      </el-select>
      <el-select v-model="query.status" size="large" placeholder="投递状态" clearable class="sel" @change="reload">
        <el-option v-for="item in STATUS_OPTIONS" :key="item.value" :value="item.value" :label="item.label" />
      </el-select>
      <el-input v-model="query.receiverId" size="large" placeholder="接收人ID" clearable class="kw" @change="reload" />
      <el-input v-model="query.receiverName" size="large" placeholder="接收人姓名" clearable class="kw" @change="reload" />
      <el-date-picker
        v-model="dateRange"
        type="daterange"
        value-format="YYYY-MM-DD"
        start-placeholder="业务日期起"
        end-placeholder="业务日期止"
        size="large"
        @change="onRangeChange"
      />
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="notifyTypeName" label="类型" width="110" />
      <el-table-column label="接收人" min-width="150">
        <template #default="{ row }">
          {{ row.receiverName || '—' }}
          <span class="rid">{{ row.receiverId }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="bizDate" label="业务日期" width="115" />
      <el-table-column prop="channel" label="渠道" width="90" />
      <el-table-column label="内容" min-width="220">
        <template #default="{ row }">
          <el-tooltip :content="row.content || ''" placement="top" :show-after="400">
            <span class="clip">{{ row.content || '—' }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="130">
        <template #default="{ row }">
          <el-tag :type="statusTag(row.status)" size="small">{{ row.statusName }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="重试" width="70">
        <template #default="{ row }">{{ row.retryCount ?? 0 }}</template>
      </el-table-column>
      <el-table-column label="失败原因" min-width="180">
        <template #default="{ row }">
          <el-tooltip v-if="row.failReason" :content="row.failReason" placement="top">
            <span class="clip danger">{{ row.failReason }}</span>
          </el-tooltip>
          <span v-else>—</span>
        </template>
      </el-table-column>
      <el-table-column prop="sendTime" label="最近发送" width="165" />
      <el-table-column label="操作" width="90" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="row.retryable"
            v-auth="'probation:notify'"
            link
            type="primary"
            :loading="retrying === row.id"
            @click="retry(row)"
          >
            重投
          </el-button>
          <span v-else class="muted">—</span>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无通知记录" /></template>
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next, sizes"
      :total="page.total"
      :current-page="page.current"
      :page-size="page.size"
      :page-sizes="[20, 50, 100]"
      @current-change="(p: number) => { query.pageNo = p; reload() }"
      @size-change="(s: number) => { query.pageSize = s; reload() }"
    />
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { fetchNotifyLogs, retryNotifyLog } from '@/api/notify'
import type { NotifyLogPage, NotifyLogQuery, NotifyLogVO } from '@/api/notify'

const STATUS_OPTIONS = [
  { value: 0, label: '待投递' },
  { value: 1, label: '成功' },
  { value: 2, label: '失败待重试' },
  { value: 3, label: '死信' },
  { value: 4, label: '已投递待消费' },
]

const query = reactive<NotifyLogQuery>({ pageNo: 1, pageSize: 20 })
const dateRange = ref<[string, string] | null>(null)
const page = ref<NotifyLogPage>({ records: [], total: 0, current: 1, size: 20 })
const loading = ref(false)
const retrying = ref<number | null>(null)

async function reload() {
  loading.value = true
  try {
    page.value = await fetchNotifyLogs({ ...query })
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

function onRangeChange() {
  query.bizDateFrom = dateRange.value?.[0]
  query.bizDateTo = dateRange.value?.[1]
  reload()
}

function statusTag(status: number): 'success' | 'danger' | 'warning' | 'info' {
  if (status === 1) {
    return 'success'
  }
  if (status === 3) {
    return 'danger'
  }
  if (status === 2) {
    return 'warning'
  }
  return 'info'
}

async function retry(row: NotifyLogVO) {
  retrying.value = row.id
  try {
    await retryNotifyLog(row.id)
    ElMessage.success('已重投，结果请看状态变化')
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    retrying.value = null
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
  max-width: 720px;
  color: var(--muted);
  font-size: 14px;
  line-height: 1.9;
  font-weight: 300;
}

.filters {
  display: flex;
  gap: 14px;
  flex-wrap: wrap;
  margin: 38px 0 22px;
}

.sel {
  width: 160px;
}

.kw {
  width: 160px;
}

.table {
  border: 1px solid var(--line);
}

.pager {
  margin-top: 18px;
  justify-content: flex-end;
}

.rid {
  margin-left: 8px;
  color: var(--muted);
  font-size: 11px;
  letter-spacing: 0.05em;
}

.clip {
  display: inline-block;
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.danger {
  color: var(--danger);
}

.muted {
  color: var(--muted);
}
</style>
