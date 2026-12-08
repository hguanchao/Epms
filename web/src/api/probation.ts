import { get, post } from './request'

/** 试用中 6 个指标卡（设计 5.5.1） */
export interface ProbationSummary {
  pendingRegular: number
  expiringSoon: number
  overdueNotLaunched: number
  overdueNotRegular: number
  aiFailed: number
  schemeError: number
}

export interface EmployeeListVO {
  dataId: string
  empId: string
  empName: string
  deptName: string
  deptCategory: string
  positionName: string
  leaderName: string
  hrbpName: string
  startDate: string
  expectedRegularDate: string
  applyDate: string
  probationStatus: number
  probationStatusName: string
  flowStatus: number
  flowStatusName: string
  schemeType: number
  schemeTypeName: string
  schemeName: string
  finalScore: number | null
  aiResult: number | null
}

export interface PageResult<T> {
  records: T[]
  total: number
  current: number
  size: number
}

export interface EmployeeQuery {
  tab?: number
  pageNo?: number
  pageSize?: number
  keyword?: string
  deptId?: string
  expectedFrom?: string
  expectedTo?: string
}

export function fetchSummary(): Promise<ProbationSummary> {
  return get('/admin/v1/probation/employees/summary')
}

export function fetchEmployees(query: EmployeeQuery): Promise<PageResult<EmployeeListVO>> {
  return get('/admin/v1/probation/employees', query)
}

export interface EmployeeDetailVO {
  dataId: string
  empId: string
  empName: string
  basicInfo: Record<string, string>
  probationInfo: {
    schemeName: string
    schemeTypeName: string
    probationStatusName: string
    assessmentStatusName: string
    flowStatusName: string
    verifyStatusName: string
    aiResultName: string
    finalScore: string
    expectedRegularDate: string
    applyDate: string
    consistency: string
  }
  standards: { seqNo: number; standardText: string; achieveStatus: string }[]
  aiSummary: string
}

export function fetchEmployeeDetail(dataId: string): Promise<EmployeeDetailVO> {
  return get(`/admin/v1/probation/employees/${dataId}/detail`)
}

export interface PostponeResultVO {
  expectedRegularDate: string
  applyDate: string
  verifyDate: string
  resultConfirmReset: boolean
}

export function postponeEmployee(dataId: string, newRegularDate: string): Promise<PostponeResultVO> {
  return post(`/admin/v1/probation/employees/${dataId}/postpone`, { newRegularDate })
}

export function urgeEmployees(dataIds: string[]): Promise<{ nodeCount: number; receiverCount: number; successCount: number; failCount: number }> {
  return post('/admin/v1/probation/employees/batch/urge', { dataIds })
}

export interface FlowLaunchResult {
  success: boolean
  billId: string
  billCode: string
  message: string
}

export function launchEmployee(dataId: string): Promise<FlowLaunchResult> {
  return post(`/admin/v1/employee-launches/${dataId}`)
}

export interface NavigatorNodeVO {
  nodeId: number
  nodeType: number
  nodeTypeName: string
  status: number
  statusName: string
  startDate: string
  endDate: string
  executorId: string
  executorName: string
  editable: boolean
}

export interface StaffOption {
  empId: string
  empName: string
  deptName: string
  positionName: string
}

export function fetchNavigatorNodes(dataId: string): Promise<NavigatorNodeVO[]> {
  return get(`/admin/v1/probation/employees/${dataId}/navigator/nodes`)
}

export function fetchCandidates(dataId: string, keyword?: string): Promise<StaffOption[]> {
  return get(`/admin/v1/probation/employees/${dataId}/navigator/candidates`, { keyword })
}

export interface PersonnelAdjustBody {
  navigatorId?: string
  nodes?: { nodeId: number; executorId: string }[]
}

export function adjustNavigator(dataId: string, body: PersonnelAdjustBody): Promise<boolean> {
  return post(`/admin/v1/probation/employees/${dataId}/navigator`, body)
}
