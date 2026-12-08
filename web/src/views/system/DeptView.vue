<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 部门管理</div>
      <h1 class="display title">组织 <span class="ghost">部门</span></h1>
      <p class="desc">后台管理组织，用于用户归属与数据权限；EPMS 业务组织（门店/HRBP）以基座推送的 ep_org 为准。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.name" size="large" placeholder="部门名称" clearable class="kw" @change="reload" />
      <el-select v-model="query.status" size="large" placeholder="状态" clearable class="kw" @change="reload">
        <el-option :value="1" label="正常" />
        <el-option :value="0" label="停用" />
      </el-select>
      <el-button v-auth="'system:dept:save'" type="primary" size="large" @click="openForm()">新增部门</el-button>
    </div>

    <el-table
      :data="tree"
      v-loading="loading"
      class="table"
      size="large"
      row-key="id"
      :tree-props="{ children: 'children' }"
      default-expand-all
    >
      <el-table-column prop="name" label="部门名称" min-width="220" />
      <el-table-column prop="code" label="编码" width="140" />
      <el-table-column prop="sort" label="排序" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:dept:save'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:dept:save'" link @click="openForm(undefined, row.id)">新增下级</el-button>
          <el-button v-auth="'system:dept:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无部门" /></template>
    </el-table>

    <el-dialog v-model="formVisible" :title="form.id ? '编辑部门' : '新增部门'" width="520">
      <el-form :model="form" label-width="90">
        <el-form-item label="上级部门">
          <el-tree-select
            v-model="form.parentId"
            :data="tree"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            check-strictly
            clearable
            class="full"
            placeholder="顶级部门留空"
          />
        </el-form-item>
        <el-form-item label="编码" required>
          <el-input v-model="form.code" placeholder="如 STORE_SH" />
        </el-form-item>
        <el-form-item label="名称" required>
          <el-input v-model="form.name" />
        </el-form-item>
        <el-form-item label="排序">
          <el-input-number v-model="form.sort" :min="1" :max="999" />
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
import { deleteDepts, fetchDeptTree, saveDept } from '@/api/system'
import type { DeptDTO, DeptQuery, DeptTreeVO } from '@/api/system'

const query = reactive<DeptQuery>({})
const tree = ref<DeptTreeVO[]>([])
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const form = reactive<DeptDTO>({})

async function reload() {
  loading.value = true
  try {
    tree.value = await fetchDeptTree(query)
  } catch {
    tree.value = []
  } finally {
    loading.value = false
  }
}

function openForm(row?: DeptTreeVO, parentId?: string) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: Number(row.id),
      parentId: row.parentId ? Number(row.parentId) : 0,
      code: row.code,
      name: row.name,
      status: row.status,
      sort: row.sort,
    })
  } else {
    Object.assign(form, { parentId: parentId ? Number(parentId) : 0, status: 1, sort: 1 })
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
    await saveDept(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: DeptTreeVO) {
  try {
    await ElMessageBox.confirm(`删除部门「${row.name}」？存在下级或用户时会被拒绝。`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteDepts([Number(row.id)])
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
