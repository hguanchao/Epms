import { get } from './request'

/** 部门情况统计节点（扁平树，前端按 parentDeptId 组装） */
export interface DepartmentStatsVO {
  deptId: string
  deptName: string
  parentDeptId: string
  deptLevel: number
  total: number
  passed: number
  failed: number
  aiPassed: number
  aiFailed: number
  aiConsistencyRate: string
  dueSoon: number
  overdueNotLaunched: number
  overdueNotRegular: number
  schemeError: number
}

export interface DepartmentStatsQuery {
  expectedFrom?: string
  expectedTo?: string
  deptCategory?: string
  deptIds?: string[]
}

export function fetchDepartmentStats(query?: DepartmentStatsQuery): Promise<DepartmentStatsVO[]> {
  return get('/admin/v1/probation/departments', query)
}
