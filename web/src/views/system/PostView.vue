<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 岗位管理</div>
      <h1 class="display title">岗位 <span class="ghost">字典</span></h1>
      <p class="desc">用于用户归属与方案匹配（岗位状态决定试用期/考核期方案类型）。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.code" size="large" placeholder="岗位编码" clearable class="kw" @change="reload" />
      <el-input v-model="query.name" size="large" placeholder="岗位名称" clearable class="kw" @change="reload" />
      <el-button v-auth="'system:post:save'" type="primary" size="large" @click="openForm()">新增岗位</el-button>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="code" label="编码" width="150" />
      <el-table-column prop="name" label="名称" min-width="180" />
      <el-table-column prop="sort" label="排序" width="80" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="140" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:post:save'" link type="primary" @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:post:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无岗位" /></template>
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

    <el-dialog v-model="formVisible" :title="form.id ? '编辑岗位' : '新增岗位'" width="460">
      <el-form :model="form" label-width="90">
        <el-form-item label="编码" required>
          <el-input v-model="form.code" placeholder="如 HRBP" />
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
import { deletePosts, pagePosts, savePost } from '@/api/system'
import type { PostDTO, PostQuery, PostVO, SystemPage } from '@/api/system'

const query = reactive<PostQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<PostVO>>({ records: [], total: 0, current: 1, size: 10 })
const loading = ref(false)
const saving = ref(false)
const formVisible = ref(false)
const form = reactive<PostDTO>({})

async function reload() {
  loading.value = true
  try {
    page.value = await pagePosts(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

function openForm(row?: PostVO) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, { id: row.id, code: row.code, name: row.name, status: row.status, sort: row.sort })
  } else {
    Object.assign(form, { status: 1, sort: 1 })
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
    await savePost(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: PostVO) {
  try {
    await ElMessageBox.confirm(`删除岗位「${row.name}」？`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deletePosts([row.id])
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
