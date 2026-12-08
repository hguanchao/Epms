<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 参数配置</div>
      <h1 class="display title">系统 <span class="ghost">参数</span></h1>
      <p class="desc">键值参数，isInternal=1 为内置参数（业务依赖，不建议删除）。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.code" size="large" placeholder="参数编码" clearable class="kw" @change="reload" />
      <el-input v-model="query.name" size="large" placeholder="参数名称" clearable class="kw" @change="reload" />
      <el-select v-model="query.isInternal" size="large" placeholder="类型" clearable class="kw" @change="reload">
        <el-option :value="1" label="内置" />
        <el-option :value="0" label="自定义" />
      </el-select>
      <el-button v-auth="'system:config:save'" type="primary" size="large" @click="openForm()">新增参数</el-button>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="name" label="名称" min-width="180" />
      <el-table-column prop="code" label="编码" width="200" />
      <el-table-column label="值" min-width="220">
        <template #default="{ row }">
          <el-tooltip :content="row.value || ''" placement="top" :show-after="400">
            <span class="clip">{{ row.value || '—' }}</span>
          </el-tooltip>
        </template>
      </el-table-column>
      <el-table-column label="类型" width="90">
        <template #default="{ row }">
          <el-tag :type="row.isInternal === 1 ? 'warning' : 'info'" size="small">
            {{ row.isInternal === 1 ? '内置' : '自定义' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:config:save'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:config:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无参数" /></template>
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next, sizes"
      :total="page.total"
      :current-page="page.current"
      :page-size="page.size"
      :page-sizes="[10, 20, 50]"
      @current-change="(p: number) => { query.current = p; reload() }"
      @size-change="(s: number) => { query.size = s; reload() }"
    />

    <el-dialog v-model="formVisible" :title="form.id ? '编辑参数' : '新增参数'" width="520">
      <el-form :model="form" label-width="90">
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="编码" required>
          <el-input v-model="form.code" placeholder="如 epm.notify.mq-enabled" />
        </el-form-item>
        <el-form-item label="值">
          <el-input v-model="form.value" type="textarea" :rows="2" />
        </el-form-item>
        <el-form-item label="类型">
          <el-radio-group v-model="form.isInternal">
            <el-radio :value="1">内置</el-radio>
            <el-radio :value="0">自定义</el-radio>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitForm">保存</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { deleteConfigs, pageConfigs, saveConfig } from '@/api/system'
import type { ConfigDTO, ConfigQuery, ConfigVO, SystemPage } from '@/api/system'

const query = reactive<ConfigQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<ConfigVO>>({ records: [], total: 0, current: 1, size: 10 })
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const form = reactive<ConfigDTO>({})

async function reload() {
  loading.value = true
  try {
    page.value = await pageConfigs(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

function openForm(row?: ConfigVO) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: row.id,
      name: row.name,
      code: row.code,
      value: row.value,
      isInternal: row.isInternal,
    })
  } else {
    Object.assign(form, { isInternal: 0 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.code || !form.name) {
    ElMessage.warning('名称与编码必填')
    return
  }
  saving.value = true
  try {
    await saveConfig(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: ConfigVO) {
  if (row.isInternal === 1) {
    ElMessage.warning('内置参数不建议删除')
    return
  }
  try {
    await ElMessageBox.confirm(`删除参数「${row.name}」？`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteConfigs([row.id])
    ElMessage.success('已删除')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

onMounted(reload)
</script>

<style scoped>
.sys-page {
  position: relative;
  z-index: 1;
}
</style>
