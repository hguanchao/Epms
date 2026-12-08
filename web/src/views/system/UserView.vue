<template>
  <section class="sys-page">
    <div class="head">
      <div class="eyebrow">SYSTEM / 用户管理</div>
      <h1 class="display title">用户 <span class="ghost">与角色</span></h1>
      <p class="desc">账号由基座组织同步，这里维护昵称、联系方式、部门岗位与角色；授权角色与重置密码仅超管可执行。</p>
    </div>

    <div class="filters">
      <el-input v-model="query.account" size="large" placeholder="账号" clearable class="kw" @change="reload" />
      <el-input v-model="query.nickname" size="large" placeholder="昵称" clearable class="kw" @change="reload" />
      <el-select v-model="query.status" size="large" placeholder="状态" clearable class="kw" @change="reload">
        <el-option :value="1" label="正常" />
        <el-option :value="0" label="停用" />
      </el-select>
      <el-button v-auth="'system:user:save'" type="primary" size="large" @click="openForm()">新增用户</el-button>
    </div>

    <el-table :data="page.records" v-loading="loading" class="table" size="large">
      <el-table-column prop="account" label="账号" width="150" />
      <el-table-column prop="nickname" label="昵称" min-width="130" />
      <el-table-column label="角色" min-width="150">
        <template #default="{ row }">
          <el-tag v-if="row.isSuper === 1" type="danger" size="small">超级管理员</el-tag>
          <span v-else class="muted">{{ row.roleId || '未分配' }}</span>
        </template>
      </el-table-column>
      <el-table-column prop="deptId" label="部门ID" width="140" />
      <el-table-column prop="postId" label="岗位ID" width="120" />
      <el-table-column prop="email" label="邮箱" min-width="170" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
            {{ row.status === 1 ? '正常' : '停用' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="createTime" label="创建时间" width="170" />
      <el-table-column label="操作" width="270" fixed="right">
        <template #default="{ row }">
          <el-button v-auth="'system:user:authorizeRole'" link type="primary" @click="openRoles(row)">授权角色</el-button>
          <el-button v-auth="'system:user:save'" link @click="openForm(row)">编辑</el-button>
          <el-button v-auth="'system:user:resetPassword'" link type="warning" @click="resetPassword(row)">重置密码</el-button>
          <el-button v-auth="'system:user:deleted'" link type="danger" @click="remove(row)">删除</el-button>
        </template>
      </el-table-column>
      <template #empty><el-empty description="暂无用户" /></template>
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

    <el-dialog v-model="formVisible" :title="form.id ? '编辑用户' : '新增用户'" width="560">
      <el-form :model="form" label-width="90">
        <el-form-item label="账号" required>
          <el-input v-model="form.account" :disabled="!!form.id" placeholder="登录账号" />
        </el-form-item>
        <el-form-item v-if="!form.id" label="初始密码">
          <el-input v-model="form.password" placeholder="留空使用系统默认密码" />
        </el-form-item>
        <el-form-item label="昵称">
          <el-input v-model="form.nickname" />
        </el-form-item>
        <el-form-item label="邮箱">
          <el-input v-model="form.email" />
        </el-form-item>
        <el-form-item label="手机">
          <el-input v-model="form.phone" />
        </el-form-item>
        <el-form-item label="部门">
          <el-tree-select
            v-model="form.deptId"
            :data="deptTree"
            node-key="id"
            :props="{ label: 'name', children: 'children' }"
            check-strictly
            clearable
            class="full"
            placeholder="选择部门"
          />
        </el-form-item>
        <el-form-item label="岗位">
          <el-select v-model="form.postId" clearable class="full" placeholder="选择岗位">
            <el-option v-for="item in postOptions" :key="item.id" :value="String(item.id)" :label="item.name" />
          </el-select>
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

    <el-dialog v-model="roleVisible" title="授权角色" width="480">
      <p class="dialog-tip">保存后该账号的菜单与按钮权限按所选角色合并生效。仅超管可执行。</p>
      <el-select v-model="selectedRoleIds" multiple class="full" placeholder="选择角色">
        <el-option v-for="item in roleOptions" :key="item.id" :value="item.id" :label="`${item.name}（${item.code}）`" />
      </el-select>
      <template #footer>
        <el-button @click="roleVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="submitRoles">保存授权</el-button>
      </template>
    </el-dialog>
  </section>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  authorizeUserRole,
  deleteUsers,
  fetchDeptTree,
  pagePosts,
  pageRoles,
  pageUsers,
  resetUserPassword,
  saveUser,
} from '@/api/system'
import type { DeptTreeVO, PostVO, RoleVO, SystemPage, UserDTO, UserQuery, UserVO } from '@/api/system'

const query = reactive<UserQuery>({ current: 1, size: 10 })
const page = ref<SystemPage<UserVO>>({ records: [], total: 0, current: 1, size: 10 })
const loading = ref(false)
const saving = ref(false)

const formVisible = ref(false)
const form = reactive<UserDTO>({})
const deptTree = ref<DeptTreeVO[]>([])
const postOptions = ref<PostVO[]>([])

const roleVisible = ref(false)
const roleOptions = ref<RoleVO[]>([])
const selectedRoleIds = ref<number[]>([])
const currentUserId = ref<number | null>(null)

async function reload() {
  loading.value = true
  try {
    page.value = await pageUsers(query)
  } catch {
    // 拦截器已弹错
  } finally {
    loading.value = false
  }
}

async function loadOptions() {
  try {
    deptTree.value = await fetchDeptTree()
  } catch {
    deptTree.value = []
  }
  try {
    postOptions.value = (await pagePosts({ current: 1, size: 200 })).records
  } catch {
    postOptions.value = []
  }
  try {
    roleOptions.value = (await pageRoles({ current: 1, size: 200 })).records
  } catch {
    roleOptions.value = []
  }
}

function openForm(row?: UserVO) {
  Object.keys(form).forEach((key) => delete (form as Record<string, unknown>)[key])
  if (row) {
    Object.assign(form, {
      id: row.id,
      account: row.account,
      nickname: row.nickname,
      email: row.email,
      phone: row.phone,
      birthday: row.birthday,
      gender: row.gender,
      address: row.address,
      status: row.status,
      deptId: row.deptId,
      postId: row.postId,
    })
  } else {
    Object.assign(form, { status: 1 })
  }
  formVisible.value = true
}

async function submitForm() {
  if (!form.account) {
    ElMessage.warning('账号必填')
    return
  }
  saving.value = true
  try {
    await saveUser(form)
    ElMessage.success('已保存')
    formVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

async function remove(row: UserVO) {
  try {
    await ElMessageBox.confirm(`删除账号「${row.account}」？该操作不可恢复。`, '确认删除', { type: 'warning' })
  } catch {
    return
  }
  try {
    await deleteUsers([row.id])
    ElMessage.success('已删除')
    reload()
  } catch {
    // 拦截器已弹错
  }
}

async function resetPassword(row: UserVO) {
  try {
    await ElMessageBox.confirm(`将「${row.account}」的密码重置为系统默认密码，并注销其所有会话？`, '重置密码', {
      type: 'warning',
    })
  } catch {
    return
  }
  try {
    await resetUserPassword(row.id)
    ElMessage.success('已重置')
  } catch {
    // 拦截器已弹错
  }
}

function openRoles(row: UserVO) {
  currentUserId.value = row.id
  selectedRoleIds.value = row.roleId
    ? row.roleId.split(',').map((item) => Number(item.trim())).filter((item) => !Number.isNaN(item))
    : []
  roleVisible.value = true
}

async function submitRoles() {
  if (!currentUserId.value) {
    return
  }
  saving.value = true
  try {
    await authorizeUserRole({ authorizeIds: selectedRoleIds.value, authorizedIds: [currentUserId.value] })
    ElMessage.success('角色授权已保存')
    roleVisible.value = false
    reload()
  } catch {
    // 拦截器已弹错
  } finally {
    saving.value = false
  }
}

onMounted(() => {
  loadOptions()
  reload()
})
</script>

<style scoped>
.sys-page {
  position: relative;
  z-index: 1;
}
</style>
