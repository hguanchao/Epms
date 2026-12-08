<template>
  <el-drawer v-model="visible" size="620px" :title="detail?.empName || '员工详情'">
    <div v-if="detail" class="drawer-body">
      <div class="eyebrow">PROFILE / 基本信息</div>
      <el-descriptions :column="2" border class="block">
        <el-descriptions-item
          v-for="(value, key) in detail.basicInfo"
          :key="key"
          :label="key"
        >
          {{ value || '—' }}
        </el-descriptions-item>
      </el-descriptions>

      <div class="eyebrow">PROBATION / 试用期状态</div>
      <el-descriptions :column="2" border class="block">
        <el-descriptions-item label="方案">{{ detail.probationInfo.schemeName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="方案类型">{{ detail.probationInfo.schemeTypeName || '—' }}</el-descriptions-item>
        <el-descriptions-item label="试用期状态">{{ detail.probationInfo.probationStatusName }}</el-descriptions-item>
        <el-descriptions-item label="流程状态">{{ detail.probationInfo.flowStatusName }}</el-descriptions-item>
        <el-descriptions-item label="评估状态">{{ detail.probationInfo.assessmentStatusName }}</el-descriptions-item>
        <el-descriptions-item label="考核数据校验">{{ detail.probationInfo.verifyStatusName }}</el-descriptions-item>
        <el-descriptions-item label="AI 评估结果">{{ detail.probationInfo.aiResultName }}</el-descriptions-item>
        <el-descriptions-item label="最终得分">{{ detail.probationInfo.finalScore || '—' }}</el-descriptions-item>
        <el-descriptions-item label="预计转正">{{ detail.probationInfo.expectedRegularDate || '—' }}</el-descriptions-item>
        <el-descriptions-item label="申请日期">{{ detail.probationInfo.applyDate || '—' }}</el-descriptions-item>
      </el-descriptions>

      <div class="eyebrow">STANDARDS / 转正标准达成</div>
      <el-table :data="detail.standards" class="block" size="small">
        <el-table-column prop="seqNo" label="#" width="50" />
        <el-table-column prop="standardText" label="标准" min-width="240" />
        <el-table-column prop="achieveStatus" label="达成" width="90" />
        <template #empty><el-empty description="未生成标准" /></template>
      </el-table>

      <div v-auth="'probation:data'" class="eyebrow">ADJUSTMENTS / 数据调整</div>
      <div v-auth="'probation:data'" class="block adjust">
        <el-alert
          v-if="adjust && !adjust.editable"
          :title="adjust.editableReason || '当前状态不允许数据调整'"
          type="info"
          :closable="false"
        />
        <template v-if="adjust && adjust.editable">
          <el-alert
            v-if="adjust.matchTime"
            :title="`方案固化时间：${adjust.matchTime}；仅下方可编辑项可调整，保存需填写调整原因并写入审计日志`"
            type="info"
            :closable="false"
            class="adjust-tip"
          />
          <div v-for="group in adjust.groups" :key="group.sourceType" class="group">
            <div class="group-title">{{ group.sourceTypeName }}</div>
            <el-table :data="group.items" size="small">
              <el-table-column label="指标" min-width="150">
                <template #default="{ row }">
                  {{ row.metricName }}
                  <el-tag v-for="tag in row.tags" :key="tag" size="small" effect="plain" class="tag">
                    {{ tag }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="当前值" width="110">
                <template #default="{ row }">{{ row.currentValue || '—' }}</template>
              </el-table-column>
              <el-table-column label="新值" min-width="150">
                <template #default="{ row }">
                  <el-select
                    v-if="row.editable && row.options.length"
                    v-model="edits[row.metricCode]"
                    size="small"
                    clearable
                    placeholder="选择新值"
                  >
                    <el-option v-for="opt in row.options" :key="opt" :value="opt" :label="opt" />
                  </el-select>
                  <el-input
                    v-else-if="row.editable"
                    v-model="edits[row.metricCode]"
                    size="small"
                    :placeholder="row.unit ? `单位：${row.unit}` : '输入新值'"
                    clearable
                  />
                  <span v-else class="locked">不可调整</span>
                </template>
              </el-table-column>
            </el-table>
          </div>
          <el-input
            v-model="adjustReason"
            type="textarea"
            :rows="2"
            maxlength="200"
            show-word-limit
            placeholder="调整原因（必填，写入审计日志）"
          />
          <div class="adjust-ops">
            <el-button
              type="primary"
              size="small"
              :loading="saving"
              :disabled="changedItems.length === 0 || !adjustReason"
              @click="saveAdjustment"
            >
              保存调整（{{ changedItems.length }} 项）
            </el-button>
          </div>
        </template>
      </div>

      <div v-auth="'probation:adjust'" class="eyebrow">PERSONNEL / 人员调整</div>
      <div v-auth="'probation:adjust'" class="block personnel">
        <div class="p-row">
          <span class="p-label">领航员</span>
          <el-select
            v-model="navigatorId"
            remote
            filterable
            clearable
            size="small"
            placeholder="搜索并选择新领航员（清空则不调整）"
            :remote-method="searchStaff"
            :loading="staffLoading"
            class="p-select"
          >
            <el-option
              v-for="opt in staffOptions"
              :key="opt.empId"
              :value="opt.empId"
              :label="`${opt.empName} · ${opt.deptName || ''}`"
            />
          </el-select>
        </div>
        <el-table :data="nodes" size="small">
          <el-table-column prop="nodeTypeName" label="环节" width="90" />
          <el-table-column prop="statusName" label="状态" width="90" />
          <el-table-column prop="endDate" label="截止" width="105" />
          <el-table-column prop="executorName" label="当前执行人" width="110" />
          <el-table-column label="改派为" min-width="170">
            <template #default="{ row }">
              <el-select
                v-if="row.editable"
                v-model="nodeEdits[row.nodeId]"
                remote
                filterable
                clearable
                size="small"
                placeholder="搜索执行人"
                :remote-method="searchStaff"
                :loading="staffLoading"
              >
                <el-option
                  v-for="opt in staffOptions"
                  :key="opt.empId"
                  :value="opt.empId"
                  :label="`${opt.empName} · ${opt.deptName || ''}`"
                />
              </el-select>
              <span v-else class="locked">不可改派</span>
            </template>
          </el-table-column>
          <template #empty><el-empty description="未生成环节" :image-size="60" /></template>
        </el-table>
        <div class="adjust-ops">
          <el-button
            type="primary"
            size="small"
            :loading="savingPersonnel"
            :disabled="!personnelChanged"
            @click="savePersonnel"
          >
            保存人员调整
          </el-button>
        </div>
      </div>

      <div class="eyebrow">AI SUMMARY / AI 总结</div>
      <div class="ai block">
        <span v-if="detail.aiSummary">{{ detail.aiSummary }}</span>
        <el-empty v-else description="尚未生成" :image-size="60" />
      </div>

      <div class="ops">
        <el-button v-auth="'probation:launch'" :loading="launching" @click="launch">发起转正</el-button>
        <el-button v-auth="'probation:postpone'" @click="postponeOpen = true">延期转正</el-button>
        <el-button v-auth="'probation:urge'" :loading="urging" @click="urge">催办</el-button>
      </div>
    </div>
    <div v-else class="loading"><el-skeleton :rows="8" animated /></div>

    <el-dialog v-model="postponeOpen" title="延期转正" width="440px" append-to-body>
      <p class="postpone-tip">
        仅「实习生通过考核期」方案可延期；新日期不得早于今天，服务端会重算申请日、
        校验日与环节起止，并按重置清单清空新周期状态。
      </p>
      <el-date-picker
        v-model="postponeDate"
        type="date"
        value-format="YYYY-MM-DD"
        placeholder="选择新的预计转正时间"
        :disabled-date="(d: Date) => d.getTime() < Date.now() - 86400000"
        style="width: 100%"
      />
      <template #footer>
        <el-button @click="postponeOpen = false">取消</el-button>
        <el-button type="primary" :disabled="!postponeDate" :loading="postponing" @click="postpone">
          确认延期
        </el-button>
      </template>
    </el-dialog>
  </el-drawer>
</template>

<script setup lang="ts">
import { computed, reactive, ref, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  adjustNavigator,
  launchEmployee,
  fetchCandidates,
  fetchEmployeeDetail,
  fetchNavigatorNodes,
  postponeEmployee,
  urgeEmployees,
} from '@/api/probation'
import type { EmployeeDetailVO, NavigatorNodeVO, StaffOption } from '@/api/probation'
import { fetchAdjustments, saveAdjustments } from '@/api/adjustment'
import type { MetricAdjustVO } from '@/api/adjustment'

const props = defineProps<{ dataId: string | null }>()
const emit = defineEmits<{ refreshed: [] }>()

const visible = ref(false)
const detail = ref<EmployeeDetailVO | null>(null)
const urging = ref(false)
const postponeOpen = ref(false)
const postponeDate = ref('')
const postponing = ref(false)
const adjust = ref<MetricAdjustVO | null>(null)
const adjustReason = ref('')
const saving = ref(false)
const edits = reactive<Record<string, string>>({})
const nodes = ref<NavigatorNodeVO[]>([])
const navigatorId = ref('')
const nodeEdits = reactive<Record<number, string>>({})
const staffOptions = ref<StaffOption[]>([])
const staffLoading = ref(false)
const savingPersonnel = ref(false)
const launching = ref(false)

const personnelChanged = computed(() => {
  const navigatorTouched = navigatorId.value !== ''
  const nodeChanges = Object.entries(nodeEdits).filter(([, executorId]) => executorId)
  return navigatorTouched || nodeChanges.length > 0
})

function searchStaff(keyword: string) {
  if (!props.dataId) {
    return
  }
  staffLoading.value = true
  fetchCandidates(props.dataId, keyword || undefined)
    .then((list) => {
      staffOptions.value = list
    })
    .catch(() => {
      staffOptions.value = []
    })
    .finally(() => {
      staffLoading.value = false
    })
}

const changedItems = computed(() => {
  const list: { metricCode: string; value: string }[] = []
  for (const group of adjust.value?.groups || []) {
    for (const item of group.items) {
      if (!item.editable) {
        continue
      }
      const next = edits[item.metricCode]
      if (next !== undefined && next !== '' && next !== item.currentValue) {
        list.push({ metricCode: item.metricCode, value: next })
      }
    }
  }
  return list
})

watch(
  () => props.dataId,
  async (dataId) => {
    visible.value = !!dataId
    detail.value = null
    adjust.value = null
    nodes.value = []
    navigatorId.value = ''
    postponeDate.value = ''
    adjustReason.value = ''
    Object.keys(edits).forEach((key) => delete edits[key])
    Object.keys(nodeEdits).forEach((key) => delete nodeEdits[Number(key)])
    if (dataId) {
      try {
        detail.value = await fetchEmployeeDetail(dataId)
      } catch {
        visible.value = false
        return
      }
      try {
        adjust.value = await fetchAdjustments(dataId)
      } catch {
        // 无权限或状态不允许时调整区留空
      }
      try {
        nodes.value = await fetchNavigatorNodes(dataId)
      } catch {
        // 无权限时人员调整区留空
      }
      searchStaff('')
    }
  },
)

watch(visible, (open) => {
  if (!open) {
    postponeOpen.value = false
  }
})

async function urge() {
  if (!props.dataId) {
    return
  }
  urging.value = true
  try {
    const result = await urgeEmployees([props.dataId])
    ElMessage.success(
      `已通知 ${result.successCount} 人，覆盖 ${result.nodeCount} 项待办环节`,
    )
  } catch {
    // 拦截器已弹错
  } finally {
    urging.value = false
  }
}

async function postpone() {
  if (!props.dataId || !postponeDate.value) {
    return
  }
  postponing.value = true
  try {
    const result = await postponeEmployee(props.dataId, postponeDate.value)
    postponeOpen.value = false
    ElMessage.success(
      `延期成功：预计转正 ${result.expectedRegularDate}，申请日 ${result.applyDate || '—'}，校验日 ${result.verifyDate || '—'}` +
        (result.resultConfirmReset ? '；结果确认已退回待开始' : ''),
    )
    detail.value = await fetchEmployeeDetail(props.dataId)
    emit('refreshed')
  } catch {
    // 拦截器已弹错
  } finally {
    postponing.value = false
  }
}

async function saveAdjustment() {
  if (!props.dataId || !adjustReason.value || changedItems.value.length === 0) {
    return
  }
  saving.value = true
  try {
    await saveAdjustments(props.dataId, adjustReason.value, changedItems.value)
    ElMessage.success(`已保存 ${changedItems.value.length} 项调整，考核数据校验将重新判定`)
    adjustReason.value = ''
    Object.keys(edits).forEach((key) => delete edits[key])
    adjust.value = await fetchAdjustments(props.dataId)
    emit('refreshed')
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function launch() {
  if (!props.dataId) {
    return
  }
  try {
    await ElMessageBox.confirm('立即校验并发起转正流程？校验异常会阻断并通知 HRBP。', '发起转正', {
      type: 'warning',
    })
  } catch {
    return
  }
  launching.value = true
  try {
    const result = await launchEmployee(props.dataId)
    if (result?.success) {
      ElMessage.success(`已发起，单据号 ${result.billCode || result.billId || ''}`)
      detail.value = await fetchEmployeeDetail(props.dataId)
      emit('refreshed')
    } else {
      ElMessage.warning(result?.message || '发起被阻断')
    }
  } catch {
    // 拦截器已弹错
  } finally {
    launching.value = false
  }
}

async function savePersonnel() {
  if (!props.dataId || !personnelChanged.value) {
    return
  }
  const body: {
    navigatorId?: string
    nodes?: { nodeId: number; executorId: string }[]
  } = {}
  if (navigatorId.value) {
    body.navigatorId = navigatorId.value
  }
  const nodeChanges = Object.entries(nodeEdits)
    .filter(([, executorId]) => executorId)
    .map(([nodeId, executorId]) => ({ nodeId: Number(nodeId), executorId }))
  if (nodeChanges.length > 0) {
    body.nodes = nodeChanges
  }
  savingPersonnel.value = true
  try {
    await adjustNavigator(props.dataId, body)
    ElMessage.success('人员调整已保存')
    navigatorId.value = ''
    Object.keys(nodeEdits).forEach((key) => delete nodeEdits[Number(key)])
    nodes.value = await fetchNavigatorNodes(props.dataId)
    detail.value = await fetchEmployeeDetail(props.dataId)
    emit('refreshed')
  } catch {
    // 拦截器已弹错（越权/状态变化/环节已结束）
  } finally {
    savingPersonnel.value = false
  }
}
</script>

<style scoped>
.drawer-body .block {
  margin: 16px 0 30px;
}

.ai {
  min-height: 80px;
  padding: 16px;
  border: 1px dashed var(--line);
  border-radius: 10px;
  color: var(--el-text-color-regular);
  font-size: 13px;
  line-height: 1.9;
  white-space: pre-wrap;
}

.ops {
  display: flex;
  gap: 12px;
  margin-top: 8px;
}

.postpone-tip {
  margin-bottom: 16px;
  color: var(--muted);
  font-size: 12px;
  line-height: 1.9;
}

.adjust .adjust-tip {
  margin-bottom: 14px;
}

.adjust .group {
  margin-bottom: 16px;
}

.adjust .group-title {
  font-size: 12px;
  letter-spacing: 0.2em;
  color: var(--acid);
  margin-bottom: 8px;
}

.adjust .tag {
  margin-left: 6px;
}

.adjust .locked {
  color: var(--muted);
  font-size: 12px;
}

.adjust-ops {
  margin: 12px 0 16px;
  display: flex;
  justify-content: flex-end;
}

.personnel .p-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 14px;
}

.personnel .p-label {
  font-size: 12px;
  letter-spacing: 0.16em;
  color: var(--muted);
  flex-shrink: 0;
}

.personnel .p-select {
  width: 100%;
}
</style>
