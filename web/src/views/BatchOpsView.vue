<template>
  <section class="batch-ops">
    <div class="head">
      <div class="eyebrow">BATCH / 方案操作台</div>
      <h1 class="display title">批量 <span class="ghost">重来</span></h1>
      <p class="desc">
        只对「待发起 / 发起失败」的数据生效；单次最多 200 人，每行一个数据ID。
        重匹配会清空旧方案与全部执行进度后按规则重跑，指定方案仅接受启用且类型匹配的方案。
      </p>
    </div>

    <div class="form">
      <el-radio-group v-model="mode" size="large">
        <el-radio-button value="rematch">重新匹配</el-radio-button>
        <el-radio-button value="assign">指定方案</el-radio-button>
      </el-radio-group>
      <el-select
        v-if="mode === 'assign'"
        v-model="schemeId"
        class="scheme"
        size="large"
        placeholder="选择启用中的方案"
        filterable
      >
        <el-option v-for="item in schemes" :key="item.id" :value="item.id" :label="item.schemeName" />
      </el-select>
      <el-input
        v-model="rawIds"
        type="textarea"
        :rows="6"
        placeholder="数据ID，每行一个（可在驾驶舱列表复制）"
      />
      <el-button
        v-auth="'probation:scheme'"
        type="primary"
        size="large"
        :loading="submitting"
        @click="submit"
      >
        执行（{{ parsedIds.length }} 人）
      </el-button>
    </div>

    <div v-if="result" class="result">
      <el-alert
        :type="result.failures.length === 0 ? 'success' : 'warning'"
        :closable="false"
        :title="`提交 ${result.total} 人，成功 ${result.success} 人，失败 ${result.failures.length} 人`"
        class="summary"
      />
      <el-table v-if="result.failures.length" :data="result.failures" size="small" class="table">
        <el-table-column prop="dataId" label="数据ID" min-width="200" />
        <el-table-column prop="reason" label="失败原因" min-width="240" />
      </el-table>
    </div>
  </section>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { batchAssign, batchRematch } from '@/api/adjustment'
import type { BatchAdjustResult } from '@/api/adjustment'
import { fetchEnabledSchemes } from '@/api/scheme'
import type { SchemeOption } from '@/api/scheme'

const mode = ref<'rematch' | 'assign'>('rematch')
const rawIds = ref('')
const schemeId = ref<number | null>(null)
const schemes = ref<SchemeOption[]>([])
const submitting = ref(false)
const result = ref<BatchAdjustResult | null>(null)

const parsedIds = computed(() =>
  rawIds.value
    .split(/\r?\n/)
    .map((line) => line.trim())
    .filter((line) => line.length > 0),
)

async function submit() {
  if (parsedIds.value.length === 0) {
    return
  }
  if (mode.value === 'assign' && !schemeId.value) {
    return
  }
  submitting.value = true
  try {
    result.value =
      mode.value === 'rematch'
        ? await batchRematch(parsedIds.value)
        : await batchAssign(parsedIds.value, schemeId.value as number)
  } catch {
    // 入参/权限校验失败已由拦截器弹出
  } finally {
    submitting.value = false
  }
}

onMounted(async () => {
  try {
    schemes.value = await fetchEnabledSchemes()
  } catch {
    // 配置服务不可达时下拉为空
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

.form {
  display: flex;
  flex-direction: column;
  gap: 18px;
  margin-top: 42px;
  max-width: 640px;
}

.scheme {
  width: 320px;
}

.result {
  margin-top: 46px;
}

.summary {
  margin-bottom: 18px;
}

.table {
  border: 1px solid var(--line);
}
</style>
