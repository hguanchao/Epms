<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 租户管理</div>
      <h1 class="display title">租户</h1>
      <p class="desc">EPMS 默认单租户（sys_* 表带 tenant_id），多租户隔离本期不启用，这里仅维护基础信息。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.code" size="large" placeholder="租户编码" clearable class="kw" @change="reload" />
      <el-input v-model="query.name" size="large" placeholder="租户名称" clearable class="kw" @change="reload" />
      <el-button v-auth="'system:tenant:save'" type="primary" size="large" @click="openForm()">新增租户</el-button>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="code" label="编码" width="150" />
      <el-table-column prop="name" label="名称" min-width="220" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createUser" label="创建人" width="150" />
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:tenant:save'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:tenant:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无租户" /></template>
    </el-table>

    <el-pagination
      class="pager"
      layout="total, prev, pager, next"
      :total="page.total"
      :current-page="page.current"
      :page-size="page.size"
      @current-change="(p: number) => { query.current = p; reload() }"
    />

    <el-dialog v-model="formVisible" :title="form.id ? '编辑租户' : '新增租户'" width="460">
      <el-form :model="form" label-width="90">
        <el-form-item label="编码" required>
          <el-input v-model="form.code" placeholder="如 000000" />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="状态">
          <el-radio-group v-model="form.status">
            <el-radio :value="1">正常</el-radio>
            <el-radio :value="0">停用</el-radio>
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
import { deleteTenants, pageTenants, saveTenant } from '@/api/system'
import type { SystemPage, TenantDTO, TenantQuery, TenantVO } from '@/api/system'

const query = reactive<TenantQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<TenantVO>>({ records: [], total: 0, current: 1, size: 10 })
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const form = reactive<TenantDTO>({})

async function reload() {
  loading.value = true
  try {
    page.value = await pageTenants(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

function openForm(row?: TenantVO) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, { id: row.id, code: row.code, name: row.name, status: row.status })
  } else {
    Object.assign(form, { status: 1 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.code || !form.name) {
    ElMessage.warning('编码与名称必填')
    return
  }
  saving.value = true
  try {
    await saveTenant(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: TenantVO) {
  try {
    await ElMessageBox.confirm(`删除租户「${row.name}」？`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteTenants([row.id])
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
