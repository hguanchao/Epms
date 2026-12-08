import { get, post } from './request'

/** 系统管理分页响应（后端 IPage 结构） */
export interface SystemPage<T> {
  records: T[]
  total: number
  current: number
  size: number
}

/** 树节点（后端 TreeNode：id/parentId 为字符串） */
export interface SystemTreeNode {
  id: string
  parentId: string
  children?: SystemTreeNode[]
}

/** 授权通用报文：authorizeIds=授予项，authorizedIds=被授权对象 */
export interface AuthorizeBody {
  authorizeIds: number[]
  authorizedIds: number[]
}

/* ============================ 用户 ============================ */

export interface UserVO {
  id: number
  tenantId: string
  account: string
  nickname: string
  avatar: string
  email: string
  phone: string
  birthday: string
  gender: number
  address: string
  isSuper: number
  status: number
  createTime: string
  deptId: string
  postId: string
  roleId: string
}

export interface UserQuery {
  current?: number
  size?: number
  account?: string
  nickname?: string
  status?: number
  deptId?: string
}

export interface UserDTO {
  id?: number
  account?: string
  password?: string
  nickname?: string
  email?: string
  phone?: string
  birthday?: string
  gender?: number
  address?: string
  status?: number
  deptId?: string
  postId?: string
  roleId?: string
}

export function pageUsers(query: UserQuery): Promise<SystemPage<UserVO>> {
  return post('/system/user/pageList', query)
}

export function saveUser(body: UserDTO): Promise<string> {
  return post('/system/user/save', body)
}

export function deleteUsers(ids: number[]): Promise<string> {
  return post('/system/user/deleted', ids)
}

export function resetUserPassword(id: number): Promise<string> {
  return post(`/system/user/resetPassword/${id}`)
}

export function authorizeUserRole(body: AuthorizeBody): Promise<string> {
  return post('/system/user/authorizeRole', body)
}

/* ============================ 角色 ============================ */

export interface RoleVO {
  id: number
  tenantId: string
  code: string
  name: string
  status: number
  dataScope: number
  sort: number
  remark: string
  createTime: string
  deptIds: number[]
}

export interface RoleQuery {
  current?: number
  size?: number
  code?: string
  name?: string
  status?: number
}

export interface RoleDTO {
  id?: number
  code?: string
  name?: string
  status?: number
  sort?: number
  remark?: string
}

export function pageRoles(query: RoleQuery): Promise<SystemPage<RoleVO>> {
  return post('/system/role/pageList', query)
}

export function saveRole(body: RoleDTO): Promise<string> {
  return post('/system/role/save', body)
}

export function deleteRoles(ids: number[]): Promise<string> {
  return post('/system/role/deleted', ids)
}

export function fetchRoleMenus(roleId: number): Promise<MenuTreeVO[]> {
  return get('/system/role/menuList', { id: roleId })
}

export function authorizeRoleMenu(body: AuthorizeBody): Promise<string> {
  return post('/system/role/authorizeMenu', body)
}

export function fetchRoleDataScope(roleId: number): Promise<RoleVO> {
  return get('/system/role/dataScope', { id: roleId })
}

export function authorizeRoleDataScope(roleId: number, dataScope: number, deptIds: number[]): Promise<string> {
  return post(`/system/role/authorizeDataScope/${roleId}/${dataScope}`, deptIds)
}

/* ============================ 菜单 ============================ */

export interface MenuTreeVO extends SystemTreeNode {
  name: string
  type: number
  icon: string
  path: string
  component: string
  perms: string
  isShow: number
  isFrame: number
  isCache: number
  status: number
  sort: number
  createTime: string
  children?: MenuTreeVO[]
}

export interface MenuQuery {
  name?: string
  type?: number
  status?: number
}

export interface MenuDTO {
  id?: number
  parentId?: number
  name?: string
  type?: number
  icon?: string
  path?: string
  component?: string
  perms?: string
  isShow?: number
  isFrame?: number
  isCache?: number
  status?: number
  sort?: number
}

export function fetchMenuTree(query?: MenuQuery): Promise<MenuTreeVO[]> {
  return post('/system/menu/treeList', query || {})
}

export function saveMenu(body: MenuDTO): Promise<string> {
  return post('/system/menu/save', body)
}

export function deleteMenus(ids: number[]): Promise<string> {
  return post('/system/menu/deleted', ids)
}

/* ============================ 部门 ============================ */

export interface DeptTreeVO extends SystemTreeNode {
  code: string
  name: string
  status: number
  sort: number
  createTime: string
  children?: DeptTreeVO[]
}

export interface DeptQuery {
  current?: number
  size?: number
  name?: string
  status?: number
}

export interface DeptDTO {
  id?: number
  parentId?: number
  code?: string
  name?: string
  status?: number
  sort?: number
}

export function pageDepts(query: DeptQuery): Promise<SystemPage<DeptTreeVO>> {
  return post('/system/dept/pageList', query)
}

export function fetchDeptTree(query?: DeptQuery): Promise<DeptTreeVO[]> {
  return post('/system/dept/treeList', query || {})
}

export function saveDept(body: DeptDTO): Promise<string> {
  return post('/system/dept/save', body)
}

export function deleteDepts(ids: number[]): Promise<string> {
  return post('/system/dept/deleted', ids)
}

/* ============================ 岗位 ============================ */

export interface PostVO {
  id: number
  tenantId: string
  code: string
  name: string
  status: number
  sort: number
  createTime: string
}

export interface PostQuery {
  current?: number
  size?: number
  code?: string
  name?: string
  status?: number
}

export interface PostDTO {
  id?: number
  code?: string
  name?: string
  status?: number
  sort?: number
}

export function pagePosts(query: PostQuery): Promise<SystemPage<PostVO>> {
  return post('/system/post/pageList', query)
}

export function savePost(body: PostDTO): Promise<string> {
  return post('/system/post/save', body)
}

export function deletePosts(ids: number[]): Promise<string> {
  return post('/system/post/deleted', ids)
}

/* ============================ 字典 ============================ */

export interface DictTreeVO extends SystemTreeNode {
  code: string
  label: string
  value: string
  sort: number
  createTime: string
  children?: DictTreeVO[]
}

export interface DictVO extends DictTreeVO {
  parentId: string
}

export interface DictQuery {
  current?: number
  size?: number
  parentId?: number
  code?: string
  label?: string
}

export interface DictDTO {
  id?: number
  parentId?: number
  code?: string
  label?: string
  value?: string
  sort?: number
}

export function fetchDictTree(query?: DictQuery): Promise<DictTreeVO[]> {
  return post('/system/dict/treeList', query || {})
}

export function pageDicts(query: DictQuery): Promise<SystemPage<DictVO>> {
  return post('/system/dict/pageList', query)
}

export function saveDict(body: DictDTO): Promise<string> {
  return post('/system/dict/save', body)
}

export function deleteDicts(ids: number[]): Promise<string> {
  return post('/system/dict/deleted', ids)
}

/* ============================ 租户 ============================ */

export interface TenantVO {
  id: number
  code: string
  name: string
  status: number
  createUser: string
  createTime: string
}

export interface TenantQuery {
  current?: number
  size?: number
  code?: string
  name?: string
  status?: number
}

export interface TenantDTO {
  id?: number
  code?: string
  name?: string
  status?: number
}

export function pageTenants(query: TenantQuery): Promise<SystemPage<TenantVO>> {
  return post('/system/tenant/pageList', query)
}

export function saveTenant(body: TenantDTO): Promise<string> {
  return post('/system/tenant/save', body)
}

export function deleteTenants(ids: number[]): Promise<string> {
  return post('/system/tenant/deleted', ids)
}

/* ============================ 区域 ============================ */

export interface RegionTreeVO extends SystemTreeNode {
  code: string
  name: string
  sort: number
  status: number
  isLeaf: boolean
  createTime: string
  children?: RegionTreeVO[]
}

export interface RegionQuery {
  parentId?: number
  name?: string
  keyword?: string
  status?: number
}

export interface RegionDTO {
  id?: number
  parentId?: number
  code?: string
  name?: string
  sort?: number
  status?: number
}

export function fetchRegionTree(query?: RegionQuery): Promise<RegionTreeVO[]> {
  return post('/system/region/treeList', query || {})
}

export function fetchRegionLazy(query: RegionQuery): Promise<RegionTreeVO[]> {
  return post('/system/region/lazyList', query)
}

export function saveRegion(body: RegionDTO): Promise<string> {
  return post('/system/region/save', body)
}

export function deleteRegions(ids: number[]): Promise<string> {
  return post('/system/region/deleted', ids)
}

/* ============================ 参数配置 ============================ */

export interface ConfigVO {
  id: number
  name: string
  code: string
  value: string
  isInternal: number
  createTime: string
}

export interface ConfigQuery {
  current?: number
  size?: number
  name?: string
  code?: string
  isInternal?: number
}

export interface ConfigDTO {
  id?: number
  name?: string
  code?: string
  value?: string
  isInternal?: number
}

export function pageConfigs(query: ConfigQuery): Promise<SystemPage<ConfigVO>> {
  return post('/system/config/pageList', query)
}

export function saveConfig(body: ConfigDTO): Promise<string> {
  return post('/system/config/save', body)
}

export function deleteConfigs(ids: number[]): Promise<string> {
  return post('/system/config/deleted', ids)
}
